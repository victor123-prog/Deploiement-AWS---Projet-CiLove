package com.cilove;
import jakarta.persistence.*;
import java.time.*;

@Entity @Table(name="auth_tokens")
public class AuthToken {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  private Long userId;
  @Column(unique=true) private String tokenHash;
  private String type;
  private Instant expiresAt;
  private boolean used;
  public AuthToken() {}
  public Long getId(){ return id; }
  public Long getUserId(){ return userId; }
  public void setUserId(Long v){ this.userId=v; }
  public String getTokenHash(){ return tokenHash; }
  public void setTokenHash(String v){ this.tokenHash=v; }
  public String getType(){ return type; }
  public void setType(String v){ this.type=v; }
  public Instant getExpiresAt(){ return expiresAt; }
  public void setExpiresAt(Instant v){ this.expiresAt=v; }
  public boolean isUsed(){ return used; }
  public void setUsed(boolean v){ this.used=v; }
}
