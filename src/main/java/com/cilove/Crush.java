package com.cilove;
import jakarta.persistence.*;
import java.time.*;

@Entity @Table(name="crushes", uniqueConstraints=@UniqueConstraint(columnNames={"fromId","toId"}))
public class Crush {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  private Long fromId;
  private Long toId;
  /** true = le destinataire a refusé ce like ; null/false = en attente de réponse */
  private Boolean declined;
  private Instant createdAt = Instant.now();
  public Crush() {}
  public Crush(Long f, Long t){ fromId=f; toId=t; }
  public Long getId(){ return id; }
  public Long getFromId(){ return fromId; }
  public void setFromId(Long v){ this.fromId=v; }
  public Boolean getDeclined(){ return declined; }
  public void setDeclined(Boolean v){ this.declined=v; }
  public Instant getCreatedAt(){ return createdAt; }
  public Long getToId(){ return toId; }
  public void setToId(Long v){ this.toId=v; }
}
