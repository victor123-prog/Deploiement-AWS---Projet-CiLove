package com.cilove;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.Principal;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api")
public class ApiController {
  private final UserRepo users; private final CrushRepo crushes; private final Profiles profiles; private final RelationService rel;
  private final SignalingHandler ws; private final ObjectMapper om = new ObjectMapper();
  public ApiController(UserRepo u, CrushRepo c, Profiles p, RelationService r, SignalingHandler w){ users=u; crushes=c; profiles=p; rel=r; ws=w; }
  private AppUser me(Principal p){ return users.findByEmail(p.getName()).orElseThrow(); }

  /** Recherche : renvoie uniquement des célibataires du sexe opposé (déduit du genre du compte connecté). */
  @GetMapping("/discover")
  public List<ProfileDto> discover(@RequestParam(required=false) Integer minAge, @RequestParam(required=false) Integer maxAge,
                                   @RequestParam(required=false) String city, Principal p){
    AppUser m = me(p);
    String opposite = "Femme".equals(m.getGender()) ? "Homme" : "Homme".equals(m.getGender()) ? "Femme" : null;
    if (opposite == null) return List.of();
    String c = city == null || city.isBlank() ? null : city;
    return profiles.dtos(profiles.discover(m.getId(), minAge, maxAge, opposite, c));
  }
  /** Page d'un utilisateur : toutes ses photos et ses informations (hors comptes bloqués, suspendus ou non vérifiés). */
  @GetMapping("/profile/{id}")
  public ResponseEntity<ProfileDto> profile(@PathVariable Long id, Principal p){
    Long m = me(p).getId();
    if (!m.equals(id) && rel.blocked(m, id)) return ResponseEntity.notFound().build();
    return users.findById(id).filter(u -> m.equals(u.getId()) || (u.isEmailVerified() && !u.isSuspended()))
      .map(u -> ResponseEntity.ok(profiles.dto(u))).orElse(ResponseEntity.notFound().build());
  }
  @PostMapping("/like/{id}")
  public Map<String,Boolean> like(@PathVariable Long id, Principal p){
    AppUser meU = me(p); Long m = meU.getId();
    boolean ok = !m.equals(id) && !rel.blocked(m,id) && users.findById(id).map(u -> !u.isSuspended() && u.isEmailVerified()).orElse(false);
    boolean fresh = false;
    if (ok && !crushes.existsByFromIdAndToId(m,id)) { crushes.save(new Crush(m,id)); fresh = true; }
    boolean match = ok && rel.mutual(m,id);
    if (fresh) notifyLike(meU, id, match);
    return Map.of("match", match);
  }
  /** Prévient la personne likée en direct (WebSocket) : « like » si elle doit répondre, « match » si le like est réciproque. Hors ligne : elle le verra à sa prochaine connexion. */
  private void notifyLike(AppUser from, Long to, boolean match){
    try { ws.push(to, om.writeValueAsString(Map.of("type", match ? "match" : "like", "profile", profiles.dto(from)))); } catch (Exception ignored) {}
  }
  /** Likes reçus auxquels je n'ai pas encore répondu. */
  @GetMapping("/likes/received")
  public List<ProfileDto> likesReceived(Principal p){ return profiles.dtos(users.likedMe(me(p).getId())); }
  /** Accepter = liker en retour : le match est créé et l'autre personne est prévenue. */
  @PostMapping("/likes/{id}/accept")
  public ResponseEntity<Map<String,Boolean>> acceptLike(@PathVariable Long id, Principal p){
    if (!crushes.existsByFromIdAndToId(id, me(p).getId())) return ResponseEntity.notFound().build();
    return ResponseEntity.ok(like(id, p));
  }
  /** Refuser : le like disparaît de ma liste et ce profil ne m'est plus proposé. La personne n'est pas notifiée du refus. */
  @PostMapping("/likes/{id}/decline")
  public ResponseEntity<Void> declineLike(@PathVariable Long id, Principal p){
    Long m = me(p).getId();
    crushes.findByFromIdAndToId(id, m).ifPresent(c -> { if (!rel.mutual(id, m)) { c.setDeclined(true); crushes.save(c); } });
    return ResponseEntity.noContent().build();
  }
  @GetMapping("/matches")
  public List<ProfileDto> matches(Principal p){ return profiles.dtos(users.matches(me(p).getId())); }
}
