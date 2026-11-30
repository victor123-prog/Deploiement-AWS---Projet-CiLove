"""
Serveur MCP « cilove-matching » : outils SQL (lecture seule) + recherche sémantique sur le champ « À propos de moi ».

Outils exposés
  get_user_profile(user_id)              SQL  : fiche d'un membre (sans e-mail ni mot de passe)
  find_candidates(user_id, limit)        SQL  : célibataires du sexe opposé, vérifiés, non bloqués, pas encore likés
  suggest_matches(user_id, k=5)          AGENT: enchaîne les deux outils SQL, calcule les embeddings, classe, extrait les points communs
  semantic_search(user_id, query, k=5)   AGENT: idem, mais classe les candidats selon une phrase libre

Sécurité : la connexion SQL est ouverte en LECTURE SEULE ; ce serveur n'a pas d'authentification -> ne jamais l'exposer
sur Internet (réseau interne Docker uniquement). Le user_id est fourni par le backend après authentification de la session.
"""
import hashlib
import logging
import os
import re
import unicodedata
from typing import Any

import anyio
import numpy as np
import psycopg
from mcp.server.fastmcp import FastMCP
from psycopg.rows import dict_row
from starlette.responses import PlainTextResponse

logging.basicConfig(level=os.getenv("LOG_LEVEL", "INFO"), format="%(asctime)s %(levelname)s %(message)s")
log = logging.getLogger("cilove-mcp")

# --------------------------------------------------------------------------------------------- Base de données
def _dsn() -> str:
    if os.getenv("DATABASE_URL"):
        return os.environ["DATABASE_URL"]
    return (f"host={os.getenv('DB_HOST', 'localhost')} port={os.getenv('DB_PORT', '5432')} dbname={os.getenv('DB_NAME', 'cilove')} "
            f"user={os.getenv('DB_USER', 'cilove')} password={os.getenv('DB_PASSWORD', 'cilove')} sslmode={os.getenv('DB_SSLMODE', 'prefer')}")


def query(sql: str, params: dict[str, Any]) -> list[dict[str, Any]]:
    """Exécute un SELECT paramétré (jamais de concaténation de texte dans le SQL) en session LECTURE SEULE."""
    with psycopg.connect(_dsn(), autocommit=True, row_factory=dict_row, connect_timeout=5,
                         options="-c default_transaction_read_only=on -c statement_timeout=5000") as conn:
        return conn.execute(sql, params).fetchall()


SQL_PROFILE = """
SELECT id, first_name, gender, city, bio, is_single,
       date_part('year', age(current_date, birth_date))::int AS age
FROM users WHERE id = %(me)s AND suspended = false AND email_verified = true
"""

SQL_CANDIDATES = """
SELECT u.id, u.first_name, u.city, u.bio,
       date_part('year', age(current_date, u.birth_date))::int AS age
FROM users me
JOIN users u ON u.gender = CASE me.gender WHEN 'Femme' THEN 'Homme' WHEN 'Homme' THEN 'Femme' END
WHERE me.id = %(me)s
  AND u.id <> me.id
  AND u.suspended = false AND u.email_verified = true AND u.is_single = true
  AND u.birth_date <= current_date - interval '18 years'
  AND coalesce(length(trim(u.bio)), 0) > 0
  AND u.id NOT IN (SELECT to_id FROM crushes WHERE from_id = me.id)
  AND u.id NOT IN (SELECT blocked_id FROM blocks WHERE blocker_id = me.id)
  AND u.id NOT IN (SELECT blocker_id FROM blocks WHERE blocked_id = me.id)
ORDER BY u.id DESC
LIMIT %(limit)s
"""

# --------------------------------------------------------------------------------------------- Texte / points communs
def norm(text: str) -> str:
    t = unicodedata.normalize("NFKD", (text or "").lower())
    return "".join(c for c in t if not unicodedata.combining(c))


def words(text: str) -> list[str]:
    return re.findall(r"[a-z0-9]+", norm(text))


# Thème -> préfixes de mots (sans accents). Un « $ » final impose le mot exact.
TOPICS: dict[str, list[str]] = {
    "Cuisine": ["cuisin", "gastronom", "recett", "patiss", "repas", "maquis", "plats$", "plat$"],
    "Musique": ["musiq", "music", "chant", "guitar", "concert", "gospel", "piano", "jazz", "rap$", "chorale"],
    "Danse": ["danse", "danser", "danseu", "dansa"],
    "Voyages": ["voyag", "visiter", "tourism", "explor", "decouvrir", "maroc", "etranger"],
    "Sport": ["sport", "foot", "basket", "natation", "course$", "courir", "jogging", "fitness", "muscul", "coach", "tennis", "gym"],
    "Nature & randonnée": ["randonn", "nature", "camper", "camping", "montagne", "plage", "jardin"],
    "Cinéma & séries": ["cinema", "film", "serie", "series", "theatre"],
    "Lecture & écriture": ["lectur", "lire$", "livre", "roman", "ecrire", "ecritur", "poesi", "ecrivain"],
    "Art & créativité": ["art$", "arts$", "artiste", "dessin", "peintur", "photograph", "expo", "creati", "design", "graphi", "musee"],
    "Technologie & jeux": ["technolog", "informatiq", "develop", "gamer", "gameu", "jeux", "manga", "anime", "code$", "programm", "web$"],
    "Famille & foi": ["famill", "croyan", "foi$", "eglise", "priere", "spirituel", "valeurs"],
    "Humour & bonne humeur": ["humo", "rire", "rires", "rigol", "joyeu", "drole", "blague"],
    "Bien-être": ["yoga", "medit", "bien-etre", "sante", "sain$", "saine", "saines", "sains$"],
    "Mode": ["mode$", "couture", "fashion", "style$"],
}


def topics_of(text: str) -> set[str]:
    ws = words(text)
    found = set()
    for label, keys in TOPICS.items():
        for w in ws:
            if any((w == k[:-1]) if k.endswith("$") else w.startswith(k) for k in keys):
                found.add(label)
                break
    return found


# --------------------------------------------------------------------------------------------- Embeddings
class Embedder:
    """Modèle d'embedding léger. Par défaut : paraphrase-multilingual-MiniLM-L12-v2 (384 dim., ONNX via fastembed, ~220 Mo, CPU).
    EMBEDDING_BACKEND=hash : repli sans modèle (sacs de mots hachés) — réservé aux tests hors-ligne."""

    def __init__(self) -> None:
        self.backend = os.getenv("EMBEDDING_BACKEND", "fastembed")
        self.cache: dict[str, np.ndarray] = {}
        if self.backend == "fastembed":
            from fastembed import TextEmbedding
            self.model_name = os.getenv("EMBEDDING_MODEL", "sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2")
            self.model = TextEmbedding(self.model_name)
        else:
            self.model_name = "hash-bow-256 (TEST UNIQUEMENT)"
            self.model = None
        log.info("Embedding : %s", self.model_name)

    def _raw(self, texts: list[str]) -> np.ndarray:
        if self.model is not None:
            return np.asarray(list(self.model.embed(texts)), dtype=np.float32)
        out = np.zeros((len(texts), 256), dtype=np.float32)
        for i, t in enumerate(texts):
            for w in words(t):
                if len(w) < 3:
                    continue
                h = int(hashlib.md5(w[:5].encode()).hexdigest(), 16)
                out[i, h % 256] += 1.0
        return out

    def encode(self, texts: list[str]) -> np.ndarray:
        keys = [hashlib.sha1(t.encode()).hexdigest() for t in texts]
        missing = [(k, t) for k, t in dict.fromkeys(zip(keys, texts)) if k not in self.cache]
        if missing:
            vecs = self._raw([t for _, t in missing])
            vecs = vecs / np.maximum(np.linalg.norm(vecs, axis=1, keepdims=True), 1e-9)
            for (k, _), v in zip(missing, vecs):
                self.cache[k] = v
            if len(self.cache) > 20000:
                self.cache.clear()
        return np.stack([self.cache[k] for k in keys])


EMB = Embedder()
EMB.encode(["warm-up"])

# --------------------------------------------------------------------------------------------- Logique métier
def _rank(my_text: str, my_topics: set[str], cands: list[dict], k: int) -> list[dict]:
    vecs = EMB.encode([my_text] + [c["bio"] for c in cands])
    sims = vecs[1:] @ vecs[0]
    ranked = []
    for c, sim in zip(cands, sims):
        theirs = topics_of(c["bio"])
        shared = sorted(my_topics & theirs)
        overlap = len(shared) / max(1, min(len(my_topics), len(theirs))) if shared else 0.0
        score = 0.8 * max(0.0, float(sim)) + 0.2 * overlap          # sémantique (80 %) + thèmes en commun (20 %)
        if shared:
            reason = "Vous aimez tous les deux : " + ", ".join(s.lower() for s in shared[:4]) + "."
        else:
            reason = "Vos présentations se ressemblent (proximité sémantique)."
        ranked.append({"user_id": c["id"], "first_name": c["first_name"], "age": c["age"], "city": c["city"],
                       "score": round(score, 3), "affinity": int(round(min(1.0, score) * 100)),
                       "shared_points": shared[:4], "reason": reason})
    ranked.sort(key=lambda r: r["score"], reverse=True)
    return ranked[:k]


def _valid_id(user_id: int) -> int:
    if not isinstance(user_id, int) or isinstance(user_id, bool) or user_id <= 0:
        raise ValueError("user_id doit être un entier positif")
    return user_id


def _profile(user_id: int) -> dict | None:
    rows = query(SQL_PROFILE, {"me": _valid_id(user_id)})
    return rows[0] if rows else None


def _candidates(user_id: int, limit: int) -> list[dict]:
    return query(SQL_CANDIDATES, {"me": _valid_id(user_id), "limit": max(1, min(int(limit), 500))})


def _suggest(user_id: int, k: int) -> dict:
    k = max(1, min(int(k), 20))
    me = _profile(user_id)
    if me is None:
        return {"status": "unknown_user", "suggestions": []}
    if len((me["bio"] or "").strip()) < 10:
        return {"status": "needs_bio", "suggestions": []}
    cands = _candidates(user_id, 300)
    if not cands:
        return {"status": "no_candidates", "suggestions": []}
    return {"status": "ok", "user_id": user_id, "model": EMB.model_name, "suggestions": _rank(me["bio"], topics_of(me["bio"]), cands, k)}


# --------------------------------------------------------------------------------------------- Serveur MCP
mcp = FastMCP("cilove-matching", host=os.getenv("MCP_HOST", "0.0.0.0"), port=int(os.getenv("MCP_PORT", "8000")),
              stateless_http=True, json_response=True)


@mcp.custom_route("/health", methods=["GET"])
async def health(_request):
    return PlainTextResponse("ok")


@mcp.tool()
async def get_user_profile(user_id: int) -> dict:
    """Fiche d'un membre actif (prénom, âge, genre, ville, « À propos de moi », statut célibataire). Requête SQL en lecture seule."""
    p = await anyio.to_thread.run_sync(_profile, user_id)
    return {"found": p is not None, "profile": p}


@mcp.tool()
async def find_candidates(user_id: int, limit: int = 200) -> dict:
    """Profils éligibles pour ce membre : célibataires du sexe opposé, vérifiés, majeurs, non suspendus, non bloqués,
    pas déjà likés, avec un « À propos de moi » renseigné. Requête SQL en lecture seule."""
    return {"candidates": await anyio.to_thread.run_sync(_candidates, user_id, limit)}


@mcp.tool()
async def suggest_matches(user_id: int, k: int = 5) -> dict:
    """Agent de suggestion : récupère le profil (SQL), les candidats (SQL), compare les « À propos de moi » par embeddings
    (recherche sémantique), extrait les points communs et renvoie les k profils les plus susceptibles de plaire."""
    return await anyio.to_thread.run_sync(_suggest, user_id, k)


@mcp.tool()
async def semantic_search(user_id: int, query_text: str, k: int = 5) -> dict:
    """Recherche sémantique libre parmi les candidats éligibles (ex. « quelqu'un qui aime la randonnée et cuisiner »)."""
    def run() -> dict:
        q = (query_text or "").strip()[:300]
        if len(q) < 3:
            return {"status": "empty_query", "suggestions": []}
        cands = _candidates(user_id, 300)
        return {"status": "ok" if cands else "no_candidates", "suggestions": _rank(q, topics_of(q), cands, max(1, min(int(k), 20))) if cands else []}
    return await anyio.to_thread.run_sync(run)


if __name__ == "__main__":
    mcp.run(transport=os.getenv("MCP_TRANSPORT", "streamable-http"))   # MCP_TRANSPORT=stdio pour Claude Desktop / Inspector
