package com.cilove;
import java.security.Principal;
import java.time.Instant;
import java.util.*;
import java.util.stream.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
/** Blocage, signalement (utilisateurs) et file de modération (administrateurs). */
@RestController
public class SafetyController {
  record ReportReq(Long reportedId, String reason, String details) {}
  record ActionReq(String action) {}
  record AdminReport(Long id, Long userId, String name, String email, boolean suspended, String reason, String details, Instant at, long openReports) {}
  static final Set<String> REASONS = Set.of("FAKE","HARASSMENT","INAPPROPRIATE","UNDERAGE","SCAM","OTHER");
  private final UserRepo users; private final BlockRepo blocks; private final ReportRepo reports; private final Profiles profiles; private final SignalingHandler ws;
  public SafetyController(UserRepo u, BlockRepo b, ReportRepo r, Profiles p, SignalingHandler w){ users=u; blocks=b; reports=r; profiles=p; ws=w; }
  private Long me(Principal p){ return users.findByEmail(p.getName()).orElseThrow().getId(); }

  @PostMapping("/api/safety/block/{id}") public ResponseEntity<Void> block(@PathVariable Long id, Principal p){
    Long m = me(p); if (!m.equals(id) && !blocks.existsByBlockerIdAndBlockedId(m,id)) blocks.save(new Block(m,id));
    return ResponseEntity.noContent().build(); }
  @DeleteMapping("/api/safety/block/{id}") public ResponseEntity<Void> unblock(@PathVariable Long id, Principal p){
    blocks.deleteByBlockerIdAndBlockedId(me(p), id); return ResponseEntity.noContent().build(); }
  @GetMapping("/api/safety/blocked") public List<ProfileDto> blocked(Principal p){
    return profiles.dtos(users.findAllById(blocks.findByBlockerId(me(p)).stream().map(Block::getBlockedId).toList())); }

  @PostMapping("/api/safety/report") public ResponseEntity<?> report(@RequestBody ReportReq r, Principal p){
    Long m = me(p);
    if (r.reportedId()==null || m.equals(r.reportedId()) || !REASONS.contains(r.reason()) || !users.existsById(r.reportedId())) return ResponseEntity.badRequest().build();
    if (!reports.existsByReporterIdAndReportedIdAndStatus(m, r.reportedId(), "OPEN")) {
      Report x = new Report(); x.setReporterId(m); x.setReportedId(r.reportedId()); x.setReason(r.reason());
      x.setDetails(r.details()==null ? null : r.details().substring(0, Math.min(1000, r.details().length()))); reports.save(x);
    }
    if (!blocks.existsByBlockerIdAndBlockedId(m, r.reportedId())) blocks.save(new Block(m, r.reportedId()));   // l'auteur du signalement ne revoit plus ce profil
    if ("UNDERAGE".equals(r.reason())) suspend(r.reportedId());   // précaution : suspicion de mineur = suspension immédiate, en attendant la revue
    return ResponseEntity.noContent().build();
  }
  private void suspend(Long id){ users.findById(id).ifPresent(u -> { u.setSuspended(true); users.save(u); ws.kick(id); }); }

  @GetMapping("/api/admin/reports") public List<AdminReport> queue(){
    var open = reports.findByStatusOrderByCreatedAtAsc("OPEN");
    Map<Long,AppUser> us = users.findAllById(open.stream().map(Report::getReportedId).collect(Collectors.toSet())).stream().collect(Collectors.toMap(AppUser::getId, x -> x));
    return open.stream().filter(r -> us.containsKey(r.getReportedId())).map(r -> { AppUser u = us.get(r.getReportedId());
      return new AdminReport(r.getId(), u.getId(), u.getFirstName(), u.getEmail(), u.isSuspended(), r.getReason(), Objects.toString(r.getDetails(),""), r.getCreatedAt(), reports.countByReportedIdAndStatus(u.getId(),"OPEN")); }).toList();
  }
  @PostMapping("/api/admin/reports/{id}/resolve") public ResponseEntity<Void> resolve(@PathVariable Long id, @RequestBody ActionReq a){
    Report r = reports.findById(id).orElse(null); if (r == null) return ResponseEntity.notFound().build();
    if ("SUSPEND".equals(a.action())) { suspend(r.getReportedId());
      reports.findByReportedIdAndStatus(r.getReportedId(), "OPEN").forEach(x -> { x.setStatus("RESOLVED"); reports.save(x); });
    } else { r.setStatus("RESOLVED"); reports.save(r); }
    return ResponseEntity.noContent().build();
  }
  @PostMapping("/api/admin/users/{id}/reinstate") public ResponseEntity<Void> reinstate(@PathVariable Long id){
    users.findById(id).ifPresent(u -> { u.setSuspended(false); users.save(u); }); return ResponseEntity.noContent().build(); }
}
