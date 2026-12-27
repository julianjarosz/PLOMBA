package pl.warszawa.plomba.user;

import java.time.Instant;
import java.util.UUID;

public record RoleChangeRequestResponse(
    UUID id,
    UUID userId,
    String userEmail,
    String userName,
    Role currentRole,
    Role requestedRole,
    String reason,
    RoleChangeRequestStatus status,
    Instant createdAt,
    UUID decidedBy,
    Instant decidedAt) {

  static RoleChangeRequestResponse from(RoleChangeRequest r) {
    AppUser user = r.getUser();
    return new RoleChangeRequestResponse(
        r.getId(),
        user.getId(),
        user.getEmail(),
        user.getName(),
        user.getRole(),
        r.getRequestedRole(),
        r.getReason(),
        r.getStatus(),
        r.getCreatedAt(),
        r.getDecidedBy() != null ? r.getDecidedBy().getId() : null,
        r.getDecidedAt());
  }
}
