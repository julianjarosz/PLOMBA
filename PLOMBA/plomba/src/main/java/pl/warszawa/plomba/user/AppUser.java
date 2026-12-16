package pl.warszawa.plomba.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
public class AppUser {

  @Id @GeneratedValue private UUID id;

  @Column(nullable = false, unique = true)
  private String googleId;

  @Column(nullable = false)
  private String email;

  private String name;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Role role = Role.CITIZEN;

  @Column(nullable = false, updatable = false)
  private Instant createdAt = Instant.now();

  protected AppUser() {}

  public AppUser(String googleId, String email, String name) {
    this.googleId = googleId;
    this.email = email;
    this.name = name;
  }

  public UUID getId() {
    return id;
  }

  public String getGoogleId() {
    return googleId;
  }

  public String getEmail() {
    return email;
  }

  public String getName() {
    return name;
  }

  public Role getRole() {
    return role;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void updateProfile(String email, String name) {
    this.email = email;
    this.name = name;
  }

  public void setRole(Role role) {
    this.role = role;
  }
}
