package com.cilove;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/** WebSocket : signalisation WebRTC (offer/answer/ice/hangup) + notifications de chat. Appels uniquement entre matchs non bloqués. */
@Component
public class SignalingHandler extends TextWebSocketHandler {
  private final Map<Long,WebSocketSession> online = new ConcurrentHashMap<>();
  private final UserRepo users; private final RelationService rel; private final ObjectMapper om = new ObjectMapper();
  public SignalingHandler(UserRepo u, RelationService r){ users=u; rel=r; }

  @Override public void afterConnectionEstablished(WebSocketSession s) throws Exception {
    var p = s.getPrincipal();
    var u = p == null ? null : users.findByEmail(p.getName()).filter(x -> !x.isSuspended()).orElse(null);
    if (u == null) { s.close(CloseStatus.POLICY_VIOLATION); return; }
    s.getAttributes().put("uid", u.getId()); online.put(u.getId(), s);
  }
  @Override protected void handleTextMessage(WebSocketSession s, TextMessage msg) throws Exception {
    Long from = (Long) s.getAttributes().get("uid");
    JsonNode n = om.readTree(msg.getPayload());
    if (from == null || !n.isObject() || !n.has("to")) return;
    String type = n.path("type").asText();
    if (!java.util.Set.of("offer","answer","ice","hangup","typing").contains(type)) return;
    long to = n.get("to").asLong();
    if (!rel.canInteract(from, to)) return;
    WebSocketSession target = online.get(to);
    if (target == null || !target.isOpen()) {
      if ("typing".equals(type)) return;          // pas d'alerte « indisponible » pour un simple indicateur de saisie
      s.sendMessage(new TextMessage("{\"type\":\"unavailable\",\"from\":" + to + "}")); return; }
    ObjectNode out = (ObjectNode) n; out.remove("to"); out.put("from", from);
    push(to, out.toString());
  }
  public boolean isOnline(Long uid){ WebSocketSession s = online.get(uid); return s != null && s.isOpen(); }
  public void push(Long uid, String json){
    WebSocketSession s = online.get(uid);
    if (s != null && s.isOpen()) synchronized (s) { try { s.sendMessage(new TextMessage(json)); } catch (IOException ignored) {} }
  }
  public void kick(Long uid){ WebSocketSession s = online.remove(uid); if (s != null) try { s.close(CloseStatus.POLICY_VIOLATION); } catch (IOException ignored) {} }
  @Override public void afterConnectionClosed(WebSocketSession s, CloseStatus st){
    Object id = s.getAttributes().get("uid"); if (id != null) online.remove((Long) id, s);
  }
}
