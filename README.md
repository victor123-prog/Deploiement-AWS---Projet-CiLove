AUTTEUR : KOUADIO KOUAKOU VICTORIEN ETUDIANT INGENIEUR


RAPPOERT POUR LE PROJET D'architecture-web : 

docker + EC2 + RDS + S3
- lien de mon app déployé sur AWS : https://16.16.102.150.sslip.io/
- ip elestic du serveur : 16.16.102.150

  Résumé : Builder une app java(springboot) + serveur MCP(recherche sémantique + requête sql) python , conteneur docker + instance EC2 Base de données RDS + S3
  Suggestion IA : On collecte les informations avec des requetés SQL pour faire de la recherche sémantique et renvoyer les 5 meilleurs profils pour un match
   
# 💘 CILove

Application web de rencontres pour la Côte d'Ivoire : profils, likes, matchs, messagerie en temps réel, appels audio/vidéo et suggestions par IA.
Interface inspirée du design AWS : bandeau coloré, boutons à halo dégradé, thèmes clair/sombre.

> Projet personnel réalisé de zéro (Spring Boot + PostgreSQL + Docker) : back-end sécurisé, front-end sans framework, déploiement AWS.

## Aperçu

### Accueil et inscription
Inscription directe (sans confirmation par e-mail), réservée aux 18 ans et plus.

![Accueil](docs/screenshots/accueil.png)

### Suggestions IA
![Suggestions IA](docs/screenshots/suggestions.png)

### Découvrir
Filtres par âge et ville, uniquement des profils célibataires du sexe opposé.

![Découvrir](docs/screenshots/decouvrir.png)

### Mes matchs
![Mes matchs](docs/screenshots/matchs.png)

### Messagerie (style Messenger)
Liste des discussions avec présence en ligne et messages non lus, bulles groupées, « Vu à hh:mm », indicateur « en train d'écrire », sélecteur d'emojis et bouton 👍.

| Liste des discussions | Emojis |
|---|---|
| ![Messages](docs/screenshots/messages.png) | ![Emojis](docs/screenshots/chat-emojis.png) |

Thème sombre :

![Chat sombre](docs/screenshots/chat-sombre.png)

### Mon profil
![Profil](docs/screenshots/profil.png)

### Mobile
| Découvrir | Chat |
|---|---|
| <img src="docs/screenshots/mobile-decouvrir.png" width="260"> | <img src="docs/screenshots/mobile-chat.png" width="260"> |

## Fonctionnalités

- Inscription / connexion, réinitialisation du mot de passe par e-mail
- Profils avec jusqu'à 6 photos (JPEG/PNG ré-encodées, EXIF supprimé)
- Découverte avec filtres, likes, matchs
- Suggestions de profils par IA (serveur MCP)
- Chat temps réel (WebSocket) : vu, saisie en cours, présence, anti-flood
- Appels audio et vidéo (WebRTC) entre matchs
- Blocage et signalement, suspension par un administrateur
- Export et suppression du compte (RGPD)
- 7 thèmes d'affichage (auto, clair, sombre, ivoire, océan, forêt, rose)

## Technologies

| Couche | Outils |
|---|---|
| Back-end | Java, Spring Boot, Spring Security, JPA/Hibernate, WebSocket |
| Base de données | PostgreSQL |
| Front-end | HTML, CSS et JavaScript natifs (page unique) |
| Stockage photos | Disque local ou Amazon S3 |
| Conteneurs | Docker, Docker Compose |
| Production | AWS (EC2, RDS, S3, IAM), Caddy (HTTPS automatique) |
| IA | Serveur MCP (Python) |

## Lancer en local

Prérequis : Docker Desktop.

```bash
git clone https://github.com/TON_COMPTE/cilove.git
cd cilove
cp .env.example .env        # puis renseigner les valeurs
docker compose up --build
```

- Application : http://localhost:8080
- Boîte mail de test (Mailpit) : http://localhost:8025

Pour l'exposer temporairement sur Internet : `ngrok http 8080`.

## Déploiement sur AWS

```bash
# sur l'instance EC2 (Ubuntu), après avoir rempli le fichier .env
docker compose -f docker-compose.prod.yml up --build -d
```

Services utilisés : EC2 (`t3.small`), RDS PostgreSQL, S3 pour les photos, rôle IAM attaché à l'instance, Elastic IP et nom de domaine (ex. `<ip>.sslip.io`) pour le HTTPS via Caddy.

## Structure

```
cilove/
├─ src/main/java/com/cilove/        contrôleurs, sécurité, entités, dépôts
├─ src/main/resources/static/       front-end (index.html, aws.css, polices)
├─ mcp_server/                      serveur MCP (suggestions IA)
├─ docker-compose.yml               développement
├─ docker-compose.prod.yml          production (Caddy, RDS, S3)
└─ .env.example                     modèle de configuration
```

## Sécurité

- Mots de passe hachés (BCrypt), sessions Spring Security
- Politique CSP stricte, en-têtes de sécurité
- Limitation de débit sur l'authentification et l'envoi de messages
- Photos servies uniquement aux membres non bloqués
- Aucun secret dans le dépôt : tout passe par `.env` (ignoré par Git)

## Workflow Git

- `main` : version stable
- une branche par fonctionnalité (`feature/...`, `fix/...`), fusionnée dans `main` via Pull Request

## Auteur

**Kouadio Victorien** : étudiant ingénieur en Data & Intelligence Artificielle, Abidjan.

