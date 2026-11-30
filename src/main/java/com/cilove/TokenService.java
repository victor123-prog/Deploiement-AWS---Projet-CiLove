package com.cilove;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
/** Jetons à usage unique (vérification e-mail, reset). Seul le hash SHA-256 est stocké en base. */
@Service
public class TokenService {
  private final TokenRepo repo;
  public TokenService(TokenRepo r){ repo=r; }
  public String create(Long uid, String type, Duration ttl){
    byte[] b = new byte[32]; new SecureRandom().nextBytes(b);
    String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    AuthToken t = new AuthToken(); t.setUserId(uid); t.setType(type); t.setTokenHash(hash(raw)); t.setExpiresAt(Instant.now().plus(ttl));
    repo.save(t); return raw;
  }
  @Transactional
  public Optional<AuthToken> consume(String raw, String type){
    if (raw == null) return Optional.empty();
    return repo.findByTokenHashAndType(hash(raw), type)
      .filter(t -> !t.isUsed() && t.getExpiresAt().isAfter(Instant.now()))
      .map(t -> { t.setUsed(true); return repo.save(t); });
  }
  private static String hash(String s){
    try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8))); }
    catch (Exception e){ throw new IllegalStateException(e); }
  }
}
