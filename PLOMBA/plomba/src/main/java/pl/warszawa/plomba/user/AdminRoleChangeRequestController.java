package pl.warszawa.plomba.user;

import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/role-requests")
public class AdminRoleChangeRequestController {

  private final RoleChangeRequestService service;

  public AdminRoleChangeRequestController(RoleChangeRequestService service) {
    this.service = service;
  }

  @GetMapping
  public List<RoleChangeRequestResponse> list(
      @RequestParam(defaultValue = "PENDING") RoleChangeRequestStatus status) {
    return service.listByStatus(status);
  }

  @PostMapping("/{id}/approve")
  public RoleChangeRequestResponse approve(
      @PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
    return service.approve(id, UUID.fromString(jwt.getSubject()));
  }

  @PostMapping("/{id}/reject")
  public RoleChangeRequestResponse reject(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
    return service.reject(id, UUID.fromString(jwt.getSubject()));
  }
}
