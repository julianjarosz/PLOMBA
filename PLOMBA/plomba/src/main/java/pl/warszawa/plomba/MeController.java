package pl.warszawa.plomba;

import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.warszawa.plomba.error.ApiException;
import pl.warszawa.plomba.error.ErrorCode;
import pl.warszawa.plomba.user.AppUser;
import pl.warszawa.plomba.user.Role;
import pl.warszawa.plomba.user.UserRepository;

@RestController
public class MeController {

  private final UserRepository users;

  public MeController(UserRepository users) {
    this.users = users;
  }

  @GetMapping("/api/me")
  public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
    AppUser user =
        users
            .findById(UUID.fromString(jwt.getSubject()))
            .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
    return new MeResponse(user.getId(), user.getEmail(), user.getName(), user.getRole());
  }

  public record MeResponse(UUID id, String email, String name, Role role) {}
}
