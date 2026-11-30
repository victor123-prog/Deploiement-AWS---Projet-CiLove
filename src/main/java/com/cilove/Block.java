package com.cilove;
import jakarta.persistence.*;
import java.time.*;

@Entity @Table(name="blocks")
public class Block {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  private Long blockerId;
  private Long blockedId;
  public Block() {}
  public Block(Long a, Long b){ blockerId=a; blockedId=b; }
  public Long getId(){ return id; }
  public Long getBlockerId(){ return blockerId; }
  public void setBlockerId(Long v){ this.blockerId=v; }
  public Long getBlockedId(){ return blockedId; }
  public void setBlockedId(Long v){ this.blockedId=v; }
}
