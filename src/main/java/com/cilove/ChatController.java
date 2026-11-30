package com.cilove;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.Principal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/chat")
public class ChatController {
  record MsgDto(Long id, Long from, String text, Instant at, Instant readAt) {}
  record ConvDto(ProfileDto peer, String lastText, Instant lastAt, boolean lastFromMe, long unread, boolean online) {}
  record SendReq(String text) {}
  private final MessageRepo msgs; private final UserRepo users; private final RelationService rel; private final SignalingHandler ws; private final ObjectMapper om; private final Profiles profiles;
  private final Map<Long,long[]> sendHits = new ConcurrentHashMap<>();   // anti-flood : 30 messages / minute / membre
  public ChatController(MessageRepo m, UserRepo u, RelationService r, SignalingHandler w, ObjectMapper o, Profiles p){ msgs=m; users=u; rel=r; ws=w; om=o; profiles=p; }
  private Long me(Principal p){ return users.findByEmail(p.getName()).orElseThrow().getId(); }
  private static MsgDto dto(Message m){ return new MsgDto(m.getId(), m.getFromId(), m.getContent(), m.getSentAt(), m.getReadAt()); }
  private void pushRead(Long peer, Long reader){ ws.push(peer, "{\"type\":\"read\",\"from\":" + reader + "}"); }   // le correspondant voit « Lu » en direct

  @GetMapping("/unread") public Map<Long,Long> unread(Principal p){
    Map<Long,Long> r = new HashMap<>(); msgs.unread(me(p)).forEach(o -> r.put((Long) o[0], (Long) o[1])); return r; }
  /** Boîte de réception : un élément par match (non bloqué), avec dernier message, non-lus et présence en ligne. Nouveaux matchs en premier. */
  @GetMapping("/conversations") public List<ConvDto> conversations(Principal p){
    Long m = me(p);
    Map<Long,Long> unread = new HashMap<>(); msgs.unread(m).forEach(o -> unread.put((Long) o[0], (Long) o[1]));
    List<AppUser> peers = users.matches(m).stream().filter(u -> rel.canInteract(m, u.getId())).toList();
    Map<Long,ProfileDto> dto = profiles.dtos(peers).stream().collect(Collectors.toMap(ProfileDto::id, d -> d));
    List<ConvDto> out = new ArrayList<>();
    for (AppUser u : peers) {
      List<Message> last = msgs.conversation(m, u.getId(), PageRequest.of(0, 1)); Message x = last.isEmpty() ? null : last.get(0);
      out.add(new ConvDto(dto.get(u.getId()), x == null ? null : x.getContent(), x == null ? null : x.getSentAt(),
        x != null && m.equals(x.getFromId()), unread.getOrDefault(u.getId(), 0L), ws.isOnline(u.getId())));
    }
    out.sort(Comparator.comparing((ConvDto c) -> c.lastAt() == null ? Instant.MAX : c.lastAt()).reversed());
    return out;
  }
  @GetMapping("/{peer}") public ResponseEntity<?> history(@PathVariable Long peer, Principal p){
    Long m = me(p); if (!rel.canInteract(m, peer)) return ResponseEntity.status(403).build();
    msgs.markRead(peer, m, Instant.now()); pushRead(peer, m);
    List<MsgDto> l = new ArrayList<>(msgs.conversation(m, peer, PageRequest.of(0, 100)).stream().map(ChatController::dto).toList());
    Collections.reverse(l); return ResponseEntity.ok(l);
  }
  @PostMapping("/{peer}/read") public ResponseEntity<Void> read(@PathVariable Long peer, Principal p){ Long m = me(p); if (!rel.canInteract(m, peer)) return ResponseEntity.status(403).build(); msgs.markRead(peer, m, Instant.now()); pushRead(peer, m); return ResponseEntity.noContent().build(); }
  @PostMapping("/{peer}") public ResponseEntity<?> send(@PathVariable Long peer, @RequestBody SendReq r, Principal p) throws Exception {
    Long m = me(p); String t = r.text() == null ? "" : r.text().trim();
    if (t.isEmpty() || t.length() > 1000) return ResponseEntity.badRequest().build();
    if (!rel.canInteract(m, peer)) return ResponseEntity.status(403).build();
    long now = System.currentTimeMillis();
    long[] w = sendHits.compute(m, (k, v) -> { if (v == null || now - v[0] > 60000) return new long[]{now, 1}; v[1]++; return v; });
    if (w[1] > 30) return ResponseEntity.status(429).build();
    Message x = new Message(); x.setFromId(m); x.setToId(peer); x.setContent(t); msgs.save(x);
    MsgDto d = dto(x);
    ws.push(peer, om.writeValueAsString(Map.of("type","chat","from",m,"id",d.id(),"text",d.text(),"at",d.at().toString())));
    return ResponseEntity.ok(d);
  }
}
