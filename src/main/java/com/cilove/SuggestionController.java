package com.cilove;
import com.fasterxml.jackson.databind.JsonNode;
import java.security.Principal;
import java.util.*;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Suggestions IA : interroge le serveur MCP (outils SQL + recherche sémantique) pour le membre CONNECTÉ uniquement. */
@RestController @RequestMapping("/api/suggestions")
public class SuggestionController {
  record Item(ProfileDto profile, int affinity, List<String> sharedPoints, String reason) {}
  private static final Logger log = LoggerFactory.getLogger(SuggestionController.class);
  private final McpClient mcp; private final UserRepo users; private final Profiles profiles;
  public SuggestionController(McpClient m, UserRepo u, Profiles p){ mcp=m; users=u; profiles=p; }

  @GetMapping
  public ResponseEntity<?> top5(Principal p){
    if (!mcp.enabled()) return ResponseEntity.status(503).body(Map.of("error", "AI_DISABLED"));
    AppUser me = users.findByEmail(p.getName()).orElseThrow();      // l'identifiant vient de la session, jamais du navigateur
    JsonNode r;
    try { r = mcp.callTool("suggest_matches", Map.of("user_id", me.getId(), "k", 5)); }
    catch (Exception e) { log.warn("Serveur de suggestions indisponible : {}", e.toString()); return ResponseEntity.status(503).body(Map.of("error", "AI_UNAVAILABLE")); }
    String status = r.path("status").asText("ok");
    List<Item> items = new ArrayList<>();
    if ("ok".equals(status)) {
      List<Long> ids = new ArrayList<>(); r.path("suggestions").forEach(s -> ids.add(s.path("user_id").asLong()));
      Map<Long, AppUser> ok = users.findAllById(ids).stream().filter(u -> u.isEmailVerified() && !u.isSuspended()).collect(Collectors.toMap(AppUser::getId, u -> u));
      Map<Long, ProfileDto> dto = profiles.dtos(new ArrayList<>(ok.values())).stream().collect(Collectors.toMap(ProfileDto::id, d -> d));
      for (JsonNode s : r.path("suggestions")) {
        ProfileDto d = dto.get(s.path("user_id").asLong()); if (d == null) continue;
        List<String> shared = new ArrayList<>(); s.path("shared_points").forEach(x -> shared.add(x.asText()));
        items.add(new Item(d, s.path("affinity").asInt(), shared, s.path("reason").asText("")));
      }
    }
    return ResponseEntity.ok(Map.of("status", status, "suggestions", items));
  }
}
