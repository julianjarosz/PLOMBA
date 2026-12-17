package pl.warszawa.plomba.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import pl.warszawa.plomba.error.ApiException;
import pl.warszawa.plomba.error.ErrorCode;

class GoogleIdTokenVerifierTests {

  private final GoogleIdTokenVerifier verifier =
      new GoogleIdTokenVerifier(
          new AuthProperties(
              List.of("test-client-id"),
              "test-secret-that-is-at-least-32-bytes-long!!",
              Duration.ofMinutes(15),
              Duration.ofDays(90)));

  @Test
  void rejectsMalformedToken() {
    assertThatThrownBy(() -> verifier.verify("not-a-jwt"))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.getCode()).isEqualTo(ErrorCode.INVALID_GOOGLE_TOKEN));
  }
}
