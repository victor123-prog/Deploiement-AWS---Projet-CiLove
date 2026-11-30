package com.cilove;
import jakarta.persistence.*;
import java.time.*;

@Entity @Table(name="messages")
public class Message {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  private Long fromId;
  private Long toId;
  @Column(length=1000) private String content;
  private Instant sentAt = Instant.now();
  private Instant readAt;
  public Message() {}
  public Long getId(){ return id; }
  public Long getFromId(){ return fromId; }
  public void setFromId(Long v){ this.fromId=v; }
  public Long getToId(){ return toId; }
  public void setToId(Long v){ this.toId=v; }
  public String getContent(){ return content; }
  public void setContent(String v){ this.content=v; }
  public Instant getSentAt(){ return sentAt; }
  public void setSentAt(Instant v){ this.sentAt=v; }
  public Instant getReadAt(){ return readAt; }
  public void setReadAt(Instant v){ this.readAt=v; }
}
