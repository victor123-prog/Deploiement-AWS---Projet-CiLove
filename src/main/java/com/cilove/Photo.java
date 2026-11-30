package com.cilove;
import jakarta.persistence.*;
import java.time.*;

@Entity @Table(name="photos")
public class Photo {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  private Long userId;
  private String storageKey;
  private Instant createdAt = Instant.now();
  public Photo() {}
  public Photo(Long u, String k){ userId=u; storageKey=k; }
  public Long getId(){ return id; }
  public Long getUserId(){ return userId; }
  public void setUserId(Long v){ this.userId=v; }
  public String getStorageKey(){ return storageKey; }
  public void setStorageKey(String v){ this.storageKey=v; }
  public Instant getCreatedAt(){ return createdAt; }
  public void setCreatedAt(Instant v){ this.createdAt=v; }
}
