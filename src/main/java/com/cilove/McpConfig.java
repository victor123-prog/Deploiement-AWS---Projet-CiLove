package com.cilove;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
@Configuration
public class McpConfig {
  /** URL du serveur MCP interne (jamais exposé sur Internet). Variable d'environnement : MCP_URL. */
  @Bean McpClient mcpClient(@Value("${app.mcp.url:}") String url){ return new McpClient(url); }
}
