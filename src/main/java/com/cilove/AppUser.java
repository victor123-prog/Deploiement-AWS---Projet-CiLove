package com.cilove;
import jakarta.persistence.*;
import java.time.*;

@Entity @Table(name="users")
public class AppUser {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @Column(unique=true,nullable=false) private String email;
  @Column(nullable=false) private String password;
  private String firstName;
  private LocalDate birthDate;
  private String gender;
  private String city;
  @Column(length=500) private String bio;
  private String role = "USER";
  private boolean emailVerified;
  private boolean suspended;
  @Column(name="is_single", columnDefinition="boolean not null default true") private boolean single = true;
  private Instant createdAt = Instant.now();
  public AppUser() {}
  public int getAge(){ return birthDate==null?0:Period.between(birthDate,LocalDate.now()).getYears(); }
  public Long getId(){ return id; }
  public String getEmail(){ return email; }
  public void setEmail(String v){ this.email=v; }
  public String getPassword(){ return password; }
  public void setPassword(String v){ this.password=v; }
  public String getFirstName(){ return firstName; }
  public void setFirstName(String v){ this.firstName=v; }
  public LocalDate getBirthDate(){ return birthDate; }
  public void setBirthDate(LocalDate v){ this.birthDate=v; }
  public String getGender(){ return gender; }
  public void setGender(String v){ this.gender=v; }
  public String getCity(){ return city; }
  public void setCity(String v){ this.city=v; }
  public String getBio(){ return bio; }
  public void setBio(String v){ this.bio=v; }
  public String getRole(){ return role; }
  public void setRole(String v){ this.role=v; }
  public boolean isEmailVerified(){ return emailVerified; }
  public void setEmailVerified(boolean v){ this.emailVerified=v; }
  public boolean isSingle(){ return single; }
  public void setSingle(boolean v){ this.single=v; }
  public boolean isSuspended(){ return suspended; }
  public void setSuspended(boolean v){ this.suspended=v; }
  public Instant getCreatedAt(){ return createdAt; }
  public void setCreatedAt(Instant v){ this.createdAt=v; }
}
