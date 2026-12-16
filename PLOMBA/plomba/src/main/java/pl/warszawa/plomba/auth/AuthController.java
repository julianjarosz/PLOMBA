package pl.warszawa.plomba.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import pl.warszawa.plomba.auth.AuthService.AuthTokens;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  @PostMapping("/google")
  public AuthTokens google(@RequestBody GoogleLoginRequest request) {
    return authService.loginWithGoogle(required(request.idToken()));
  }

  @PostMapping("/refresh")
  public AuthTokens refresh(@RequestBody RefreshRequest request) {
    return authService.refresh(required(request.refreshToken()));
  }

  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void logout(@RequestBody RefreshRequest request) {
    authService.logout(required(request.refreshToken()));
  }

  private static String required(String value) {
    if (value == null || value.isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token is required");
    }
    return value;
  }

  public record GoogleLoginRequest(String idToken) {}

  public record RefreshRequest(String refreshToken) {}
}
