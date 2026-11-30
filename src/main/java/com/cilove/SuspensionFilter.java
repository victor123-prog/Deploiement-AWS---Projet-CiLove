package com.cilove;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
/** Coupe immédiatement les sessions des comptes suspendus ou supprimés. */
public class SuspensionFilter extends OncePerRequestFilter {
  private final UserRepo users;
  public SuspensionFilter(UserRepo u){ users=u; }
  @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
    var a = SecurityContextHolder.getContext().getAuthentication();
    if (a != null && a.isAuthenticated() && !(a instanceof AnonymousAuthenticationToken)) {
      boolean ok = users.findByEmail(a.getName()).map(u -> !u.isSuspended()).orElse(false);
      if (!ok) { SecurityContextHolder.clearContext(); HttpSession s = req.getSession(false); if (s != null) s.invalidate(); res.setStatus(401); return; }
    }
    chain.doFilter(req, res);
  }
}
