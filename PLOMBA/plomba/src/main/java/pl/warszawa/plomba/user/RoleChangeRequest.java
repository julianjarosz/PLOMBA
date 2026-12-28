package pl.warszawa.plomba.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "role_change_requests")
public class RoleChangeRequest {

  @Id @GeneratedValue private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private AppUser user;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Role requestedRole;

  private String reason;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private RoleChangeRequestStatus status = RoleChangeRequestStatus.PENDING;

  @Column(nullable = false, updatable = false)
  private Instant createdAt = Instant.now();

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "decided_by")
  private AppUser decidedBy;

  private Instant decidedAt;

  protected RoleChangeRequest() {}

  public RoleChangeRequest(AppUser user, Role requestedRole, String reason) {
    this.user = user;
    this.requestedRole = requestedRole;
    this.reason = reason;
  }

  public UUID getId() {
    return id;
  }

  public AppUser getUser() {
    return user;
  }

  public Role getRequestedRole() {
    return requestedRole;
  }

  public String getReason() {
    return reason;
  }

  public RoleChangeRequestStatus getStatus() {
    return status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public AppUser getDecidedBy() {
    return decidedBy;
  }

  public Instant getDecidedAt() {
    return decidedAt;
  }

  public void approve(AppUser admin) {
    decide(admin, RoleChangeRequestStatus.APPROVED);
    user.setRole(requestedRole);
  }

  public void reject(AppUser admin) {
    decide(admin, RoleChangeRequestStatus.REJECTED);
  }

  private void decide(AppUser admin, RoleChangeRequestStatus newStatus) {
    this.status = newStatus;
    this.decidedBy = admin;
    this.decidedAt = Instant.now();
  }
}
