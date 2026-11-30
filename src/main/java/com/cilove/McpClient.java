package com.cilove;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/** Client MCP minimal (Streamable HTTP, JSON-RPC 2.0) : appelle un outil du serveur Python « cilove-matching » (mode sans état). */
public class McpClient {
  private final URI uri; private final HttpClient http; private final Duration timeout;
  private final ObjectMapper om = new ObjectMapper(); private final AtomicLong ids = new AtomicLong();
  public McpClient(String url){ this(url, Duration.ofSeconds(15)); }
  public McpClient(String url, Duration timeout){
    this.uri = url == null || url.isBlank() ? null : URI.create(url); this.timeout = timeout;
    this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
  }
  public boolean enabled(){ return uri != null; }

  /** Appelle un outil et renvoie son résultat JSON (le serveur renvoie un objet JSON sérialisé dans content[0].text). */
  public JsonNode callTool(String tool, Map<String,Object> args) throws IOException, InterruptedException {
    ObjectNode req = om.createObjectNode(); req.put("jsonrpc", "2.0"); req.put("id", ids.incrementAndGet()); req.put("method", "tools/call");
    ObjectNode params = req.putObject("params"); params.put("name", tool); params.set("arguments", om.valueToTree(args));
    HttpRequest r = HttpRequest.newBuilder(uri).timeout(timeout)
      .header("Content-Type", "application/json").header("Accept", "application/json, text/event-stream")
      .POST(HttpRequest.BodyPublishers.ofString(om.writeValueAsString(req))).build();
    HttpResponse<String> res = http.send(r, HttpResponse.BodyHandlers.ofString());
    if (res.statusCode() != 200) throw new IOException("MCP HTTP " + res.statusCode());
    JsonNode root = om.readTree(extractJson(res.body()));
    if (root.has("error")) throw new IOException("MCP erreur : " + root.path("error").path("message").asText("?"));
    JsonNode result = root.path("result");
    if (result.path("isError").asBoolean(false)) throw new IOException("MCP outil en erreur : " + result.path("content").path(0).path("text").asText("?"));
    JsonNode structured = result.path("structuredContent");
    if (structured.isObject() && structured.has("status")) return structured;
    return om.readTree(result.path("content").path(0).path("text").asText("{}"));
  }
  /** Le serveur répond en JSON ; si un proxy le convertit en flux SSE (« data: {...} »), on récupère le dernier message. */
  private static String extractJson(String body){
    String b = body.strip();
    if (b.startsWith("{")) return b;
    String last = null;
    for (String line : b.split("\\R")) if (line.startsWith("data:")) last = line.substring(5).strip();
    if (last == null) throw new IllegalStateException("Réponse MCP illisible");
    return last;
  }
}
