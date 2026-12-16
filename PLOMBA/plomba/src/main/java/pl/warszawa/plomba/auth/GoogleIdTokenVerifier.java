package pl.warszawa.plomba.auth;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class GoogleIdTokenVerifier {
  private static final String GOOGLE_JWKS = "https://www.googleapis.com/oauth2/v3/certs";
  private static final Set<String> GOOGLE_ISSUERS =
      Set.of("https://accounts.google.com", "accounts.google.com");

  private final JwtDecoder decoder;

  public GoogleIdTokenVerifier(AuthProperties props) {
    List<String> clientIds = props.googleClientIds();
    NimbusJwtDecoder nimbus = NimbusJwtDecoder.withJwkSetUri(GOOGLE_JWKS).build();
    nimbus.setJwtValidator(
        new DelegatingOAuth2TokenValidator<>(
            new JwtTimestampValidator(),
            new JwtClaimValidator<String>("iss", GOOGLE_ISSUERS::contains),
            new JwtClaimValidator<Collection<String>>(
                "aud", aud -> aud != null && aud.stream().anyMatch(clientIds::contains)),
            new JwtClaimValidator<Object>(
                "email_verified", v -> Boolean.TRUE.equals(v) || "true".equals(v))));
    this.decoder = nimbus;
  }

  public GoogleUser verify(String idToken) {
    try {
      Jwt jwt = decoder.decode(idToken);
      return new GoogleUser(
          jwt.getSubject(), jwt.getClaimAsString("email"), jwt.getClaimAsString("name"));
    } catch (JwtException e) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Google ID token");
    }
  }

  public record GoogleUser(String googleId, String email, String name) {}
}
