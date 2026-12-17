package pl.warszawa.plomba.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import pl.warszawa.plomba.auth.AuthService.AuthTokens;
import pl.warszawa.plomba.auth.GoogleIdTokenVerifier.GoogleUser;
import pl.warszawa.plomba.error.ApiException;
import pl.warszawa.plomba.error.ErrorCode;
import pl.warszawa.plomba.user.AppUser;
import pl.warszawa.plomba.user.Role;
import pl.warszawa.plomba.user.UserRepository;

@SpringBootTest
class AuthServiceTests {

  @Autowired AuthService authService;
  @Autowired UserRepository users;
  @Autowired RefreshTokenRepository refreshTokens;
  @Autowired SecretKey jwtSigningKey;

  @MockitoBean GoogleIdTokenVerifier googleVerifier;

  @BeforeEach
  void setUp() {
    refreshTokens.deleteAll();
    users.deleteAll();
    when(googleVerifier.verify("google-token"))
        .thenReturn(new GoogleUser("google-123", "ala@pw.edu.pl", "Ala"));
  }

  @Test
  void newUserIsCreatedWithCitizenRole() {
    AuthTokens tokens = authService.loginWithGoogle("google-token");

    AppUser user = users.findByGoogleId("google-123").orElseThrow();
    assertThat(user.getRole()).isEqualTo(Role.CITIZEN);
    assertThat(user.getEmail()).isEqualTo("ala@pw.edu.pl");

    Jwt jwt = NimbusJwtDecoder.withSecretKey(jwtSigningKey).build().decode(tokens.accessToken());
    assertThat(jwt.getSubject()).isEqualTo(user.getId().toString());
    assertThat(jwt.getClaimAsStringList("roles")).containsExactly("CITIZEN");
    assertThat(tokens.refreshToken()).isNotBlank();
  }

  @Test
  void secondLoginReusesUserAndUpdatesProfile() {
    authService.loginWithGoogle("google-token");
    when(googleVerifier.verify("google-token"))
        .thenReturn(new GoogleUser("google-123", "ala@pw.edu.pl", "Ala Nowak"));

    authService.loginWithGoogle("google-token");

    assertThat(users.count()).isEqualTo(1);
    assertThat(users.findByGoogleId("google-123").orElseThrow().getName()).isEqualTo("Ala Nowak");
  }

  @Test
  void refreshReturnsNewTokensAndOldOneStopsWorking() {
    AuthTokens first = authService.loginWithGoogle("google-token");

    AuthTokens second = authService.refresh(first.refreshToken());

    assertThat(second.refreshToken()).isNotEqualTo(first.refreshToken());
    assertUnauthorized(() -> authService.refresh(first.refreshToken()));
  }

  @Test
  void logoutRevokesRefreshToken() {
    AuthTokens tokens = authService.loginWithGoogle("google-token");

    authService.logout(tokens.refreshToken());

    assertUnauthorized(() -> authService.refresh(tokens.refreshToken()));
  }

  @Test
  void invalidGoogleTokenIsRejected() {
    when(googleVerifier.verify("bad")).thenThrow(new ApiException(ErrorCode.INVALID_GOOGLE_TOKEN));

    assertUnauthorized(() -> authService.loginWithGoogle("bad"));
    assertThat(users.count()).isZero();
  }

  private static void assertUnauthorized(Runnable action) {
    assertThatThrownBy(action::run)
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));
  }
}
