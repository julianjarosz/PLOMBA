package pl.warszawa.plomba.proposal;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.warszawa.plomba.pagination.PageResponse;
import pl.warszawa.plomba.user.Role;

@RestController
@RequestMapping("/api/reports/{id}/proposals")
public class ProposalController {
  private final ProposalService proposals;

  public ProposalController(ProposalService proposals) {
    this.proposals = proposals;
  }

  /** Only citizens propose projects (ADR 1); SecurityConfig enforces it. */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ProposalResponse create(
      @PathVariable UUID id,
      @AuthenticationPrincipal Jwt jwt,
      @RequestBody CreateProposalRequest request) {
    return proposals.create(id, UUID.fromString(jwt.getSubject()), request);
  }

  @GetMapping
  public PageResponse<ProposalResponse> list(
      @PathVariable UUID id,
      Authentication authentication,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return proposals.list(
        id, UUID.fromString(authentication.getName()), role(authentication), page, size);
  }

  private static Role role(Authentication authentication) {
    for (Role role : new Role[] {Role.ADMIN, Role.MANAGER}) {
      if (authentication.getAuthorities().stream()
          .anyMatch(a -> ("ROLE_" + role).equals(a.getAuthority()))) return role;
    }
    return Role.CITIZEN;
  }
}
