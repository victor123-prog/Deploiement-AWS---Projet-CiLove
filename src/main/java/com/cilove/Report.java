package com.cilove;
import jakarta.persistence.*;
import java.time.*;

@Entity @Table(name="reports")
public class Report {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  private Long reporterId;
  private Long reportedId;
  private String reason;
  @Column(length=1000) private String details;
  private String status = "OPEN";
  private Instant createdAt = Instant.now();
  public Report() {}
  public Long getId(){ return id; }
  public Long getReporterId(){ return reporterId; }
  public void setReporterId(Long v){ this.reporterId=v; }
  public Long getReportedId(){ return reportedId; }
  public void setReportedId(Long v){ this.reportedId=v; }
  public String getReason(){ return reason; }
  public void setReason(String v){ this.reason=v; }
  public String getDetails(){ return details; }
  public void setDetails(String v){ this.details=v; }
  public String getStatus(){ return status; }
  public void setStatus(String v){ this.status=v; }
  public Instant getCreatedAt(){ return createdAt; }
  public void setCreatedAt(Instant v){ this.createdAt=v; }
}
