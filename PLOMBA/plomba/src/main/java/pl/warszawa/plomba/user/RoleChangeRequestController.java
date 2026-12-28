package pl.warszawa.plomba.user;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/role-requests")
public class RoleChangeRequestController {

  private final RoleChangeRequestService service;

  public RoleChangeRequestController(RoleChangeRequestService service) {
    this.service = service;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public RoleChangeRequestResponse create(
      @AuthenticationPrincipal Jwt jwt, @RequestBody CreateRoleChangeRequest request) {
    return service.create(
        UUID.fromString(jwt.getSubject()), request.requestedRole(), request.reason());
  }

  @GetMapping("/me")
  public List<RoleChangeRequestResponse> mine(@AuthenticationPrincipal Jwt jwt) {
    return service.listMine(UUID.fromString(jwt.getSubject()));
  }

  public record CreateRoleChangeRequest(Role requestedRole, String reason) {}
}
