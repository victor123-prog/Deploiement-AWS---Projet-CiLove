package com.cilove;
import jakarta.servlet.http.*;
import java.security.Principal;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
/** Droits RGPD / loi 2013-450 : rectification, export (portabilité) et suppression du compte. */
@RestController @RequestMapping("/api/account")
public class AccountController {
  record ProfileReq(String firstName, String city, String bio, String gender, Boolean single) {}
  private final UserRepo users; private final PhotoRepo photos; private final MessageRepo msgs; private final CrushRepo crushes;
  private final BlockRepo blocks; private final TokenRepo tokens; private final PhotoStorage storage; private final PasswordEncoder enc; private final SignalingHandler ws;
  public AccountController(UserRepo u, PhotoRepo p, MessageRepo m, CrushRepo c, BlockRepo b, TokenRepo t, PhotoStorage s, PasswordEncoder e, SignalingHandler w){
    users=u; photos=p; msgs=m; crushes=c; blocks=b; tokens=t; storage=s; enc=e; ws=w; }
  private AppUser me(Principal p){ return users.findByEmail(p.getName()).orElseThrow(); }

  @PutMapping("/profile") public ResponseEntity<Void> update(@RequestBody ProfileReq r, Principal p){
    AppUser u = me(p);
    if (r.firstName()!=null && !r.firstName().isBlank()) u.setFirstName(r.firstName().trim().substring(0, Math.min(50, r.firstName().trim().length())));
    if (r.city()!=null) u.setCity(r.city().substring(0, Math.min(80, r.city().length())));
    if (r.bio()!=null) u.setBio(r.bio().substring(0, Math.min(500, r.bio().length())));
    if (List.of("Femme","Homme").contains(r.gender())) u.setGender(r.gender());
    if (r.single()!=null) u.setSingle(r.single());
    users.save(u); return ResponseEntity.noContent().build();
  }
  @GetMapping("/export") public ResponseEntity<Map<String,Object>> export(Principal p){
    AppUser u = me(p); Map<String,Object> d = new LinkedHashMap<>();
    d.put("compte", Map.of("email",u.getEmail(),"prenom",u.getFirstName(),"dateNaissance",String.valueOf(u.getBirthDate()),"genre",u.getGender(),
      "ville",Objects.toString(u.getCity(),""),"bio",Objects.toString(u.getBio(),""),"creeLe",u.getCreatedAt().toString()));
    d.put("photos", photos.findByUserIdOrderByIdAsc(u.getId()).stream().map(x -> "/api/photos/" + x.getId()).toList());
    d.put("likesEnvoyes", crushes.findByFromId(u.getId()).stream().map(Crush::getToId).toList());
    d.put("messages", msgs.findByFromIdOrToId(u.getId(), u.getId()).stream().map(m -> Map.of("de",m.getFromId(),"a",m.getToId(),"texte",m.getContent(),"date",m.getSentAt().toString())).toList());
    d.put("utilisateursBloques", blocks.findByBlockerId(u.getId()).stream().map(Block::getBlockedId).toList());
    return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=cilove-mes-donnees.json").body(d);
  }
  @DeleteMapping @Transactional public ResponseEntity<?> delete(@RequestBody Map<String,String> b, Principal p, HttpServletRequest req){
    AppUser u = me(p);
    if (!enc.matches(b.getOrDefault("password",""), u.getPassword())) return ResponseEntity.status(403).body(Map.of("error","BAD_CREDENTIALS"));
    Long id = u.getId();
    photos.findByUserIdOrderByIdAsc(id).forEach(x -> storage.delete(x.getStorageKey()));
    photos.deleteByUserId(id); msgs.deleteByFromIdOrToId(id,id); crushes.deleteByFromIdOrToId(id,id);
    blocks.deleteByBlockerIdOrBlockedId(id,id); tokens.deleteByUserId(id);
    users.delete(u);   // les signalements dont il est l'objet sont conservés pour la sécurité des autres membres (durée limitée, voir politique de confidentialité)
    ws.kick(id); HttpSession s = req.getSession(false); if (s != null) s.invalidate(); SecurityContextHolder.clearContext();
    return ResponseEntity.noContent().build();
  }
}
