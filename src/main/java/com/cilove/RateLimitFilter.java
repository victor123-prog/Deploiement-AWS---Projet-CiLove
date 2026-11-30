package com.cilove;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
/** Anti brute-force : 20 requêtes POST /api/auth/* par minute et par IP (mémoire locale ; utiliser WAF/Redis si plusieurs instances). */
@Component
public class RateLimitFilter extends OncePerRequestFilter {
  private final Map<String,long[]> hits = new ConcurrentHashMap<>();
  @Override protected boolean shouldNotFilter(HttpServletRequest r){ return !("POST".equals(r.getMethod()) && r.getRequestURI().startsWith("/api/auth/")); }
  @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
    long now = System.currentTimeMillis(); if (hits.size() > 10000) hits.clear();
    long[] w = hits.compute(req.getRemoteAddr(), (k,v) -> { if (v==null || now-v[0] > 60000) return new long[]{now,1}; v[1]++; return v; });
    if (w[1] > 20) { res.setStatus(429); return; }
    chain.doFilter(req, res);
  }
}
