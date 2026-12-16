package pl.warszawa.plomba.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import pl.warszawa.plomba.user.AppUser;

@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

  @Id @GeneratedValue private UUID id;

  @Column(nullable = false, unique = true, length = 64)
  private String tokenHash;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private AppUser user;

  @Column(nullable = false)
  private Instant expiresAt;

  @Column(nullable = false, updatable = false)
  private Instant createdAt = Instant.now();

  protected RefreshToken() {}

  public RefreshToken(String tokenHash, AppUser user, Instant expiresAt) {
    this.tokenHash = tokenHash;
    this.user = user;
    this.expiresAt = expiresAt;
  }

  public AppUser getUser() {
    return user;
  }

  public boolean isExpired(Instant now) {
    return !expiresAt.isAfter(now);
  }
}
