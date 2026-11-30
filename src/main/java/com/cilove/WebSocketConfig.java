package com.cilove;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.*;
@Configuration @EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
  private final SignalingHandler handler;
  public WebSocketConfig(SignalingHandler h){ handler=h; }
  @Override public void registerWebSocketHandlers(WebSocketHandlerRegistry r){ r.addHandler(handler, "/ws/signal"); } // même origine uniquement
}
