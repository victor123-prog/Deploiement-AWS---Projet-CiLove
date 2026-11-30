package com.cilove;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/auth")
public class AuthController {
  record RegisterReq(@Email @NotBlank String email, @Size(min=8,max=100) String password, @NotBlank @Size(max=50) String firstName,
                     @NotNull LocalDate birthDate, String gender, @Size(max=80) String city, @Size(max=500) String bio, boolean acceptTerms) {}
  record LoginReq(String email, String password) {}
  record EmailReq(String email) {}
  record ResetReq(String token, @Size(min=8,max=100) String password) {}
  record MeDto(ProfileDto profile, String email, String role, LocalDate birthDate) {}

  private final UserRepo users; private final PasswordEncoder enc; private final AuthenticationManager am;
  private final TokenService tokens; private final MailService mail; private final Profiles profiles; private final TokenRepo tokenRepo;
  private final HttpSessionSecurityContextRepository repo = new HttpSessionSecurityContextRepository();
  @Value("${app.admin-email:}") private String adminEmail;
  public AuthController(UserRepo u, PasswordEncoder e, AuthenticationManager a, TokenService t, MailService m, Profiles p, TokenRepo tr){
    users=u; enc=e; am=a; tokens=t; mail=m; profiles=p; tokenRepo=tr; }

  private static ResponseEntity<?> err(int code, String e){ return ResponseEntity.status(code).body(Map.of("error", e)); }
  private MeDto me(AppUser u){ return new MeDto(profiles.dto(u), u.getEmail(), u.getRole(), u.getBirthDate()); }

  @PostMapping("/register")
  public ResponseEntity<?> register(@Valid @RequestBody RegisterReq r, HttpServletRequest req, HttpServletResponse res){
    if (!r.acceptTerms()) return err(400, "TERMS");
    // Vérification de l'âge côté serveur (18 ans révolus, date plausible)
    if (r.birthDate().isBefore(LocalDate.of(1900,1,1)) || Period.between(r.birthDate(), LocalDate.now()).getYears() < 18) return err(400, "UNDERAGE");
    if (!List.of("Femme","Homme").contains(r.gender())) return err(400, "GENDER");
    String email = r.email().toLowerCase();
    if (users.findByEmail(email).isPresent()) return err(409, "EMAIL_TAKEN");
    AppUser u = new AppUser();
    u.setEmail(email); u.setPassword(enc.encode(r.password())); u.setFirstName(r.firstName().trim());
    u.setBirthDate(r.birthDate()); u.setGender(r.gender()); u.setCity(r.city()); u.setBio(r.bio());
    u.setEmailVerified(true);   // plus de confirmation par e-mail : le compte est actif immédiatement
    if (!adminEmail.isBlank() && adminEmail.equalsIgnoreCase(email)) u.setRole("ADMIN");
    users.save(u);
    try {   // connexion automatique après l'inscription
      var auth = am.authenticate(new UsernamePasswordAuthenticationToken(email, r.password()));
      SecurityContext ctx = SecurityContextHolder.createEmptyContext(); ctx.setAuthentication(auth);
      SecurityContextHolder.setContext(ctx); repo.saveContext(ctx, req, res);
    } catch (AuthenticationException e) { return err(500, "LOGIN_FAILED"); }
    return ResponseEntity.status(201).body(me(u));
  }
  @GetMapping("/verify")
  public ResponseEntity<Void> verify(@RequestParam String token){
    var t = tokens.consume(token, "VERIFY");
    t.flatMap(x -> users.findById(x.getUserId())).ifPresent(u -> { u.setEmailVerified(true); users.save(u); });
    return ResponseEntity.status(302).header("Location", t.isPresent() ? "/?verified=1" : "/?verified=0").build();
  }
  @PostMapping("/resend")
  public ResponseEntity<?> resend(@RequestBody EmailReq r){
    if (r.email() != null) users.findByEmail(r.email().toLowerCase()).filter(u -> !u.isEmailVerified())
      .ifPresent(u -> mail.sendVerification(u, tokens.create(u.getId(), "VERIFY", Duration.ofHours(24))));
    return ResponseEntity.accepted().build();
  }
  @PostMapping("/login")
  public ResponseEntity<?> login(@RequestBody LoginReq r, HttpServletRequest req, HttpServletResponse res){
    if (r.email()==null || r.password()==null) return err(401, "BAD_CREDENTIALS");
    String email = r.email().toLowerCase();
    var u = users.findByEmail(email).orElse(null);
    // Comptes créés avant la suppression de la confirmation par e-mail : on les active à la première connexion
    if (u != null && !u.isEmailVerified() && enc.matches(r.password(), u.getPassword())) { u.setEmailVerified(true); users.save(u); }
    try {
      var auth = am.authenticate(new UsernamePasswordAuthenticationToken(email, r.password()));
      SecurityContext ctx = SecurityContextHolder.createEmptyContext(); ctx.setAuthentication(auth);
      SecurityContextHolder.setContext(ctx); repo.saveContext(ctx, req, res);
      return ResponseEntity.ok(me(users.findByEmail(email).orElseThrow()));
    } catch (DisabledException e) { return err(403, "SUSPENDED");
    } catch (AuthenticationException e) { return err(401, "BAD_CREDENTIALS"); }
  }
  @PostMapping("/forgot")
  public ResponseEntity<?> forgot(@RequestBody EmailReq r){
    if (r.email() != null) users.findByEmail(r.email().toLowerCase()).filter(AppUser::isEmailVerified).ifPresent(u -> {
      tokenRepo.deleteByUserIdAndType(u.getId(), "RESET");
      mail.sendReset(u, tokens.create(u.getId(), "RESET", Duration.ofHours(1))); });
    return ResponseEntity.accepted().build();   // réponse identique que le compte existe ou non
  }
  @PostMapping("/reset")
  public ResponseEntity<?> reset(@Valid @RequestBody ResetReq r){
    var t = tokens.consume(r.token(), "RESET");
    if (t.isEmpty()) return err(400, "INVALID_TOKEN");
    users.findById(t.get().getUserId()).ifPresent(u -> { u.setPassword(enc.encode(r.password())); users.save(u); });
    return ResponseEntity.noContent().build();
  }
  @GetMapping("/me")
  public ResponseEntity<?> me(Principal p){
    if (p == null) return err(401, "UNAUTHENTICATED");
    return ResponseEntity.ok(me(users.findByEmail(p.getName()).orElseThrow()));
  }
  @PostMapping("/logout")
  public ResponseEntity<Void> logout(HttpServletRequest req){
    HttpSession s = req.getSession(false); if (s != null) s.invalidate(); SecurityContextHolder.clearContext();
    return ResponseEntity.noContent().build();
  }
}
