package pl.warszawa.plomba.auth;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("plomba.auth")
public record AuthProperties(
    List<String> googleClientIds,
    String jwtSecret,
    Duration accessTokenTtl,
    Duration refreshTokenTtl) {
  public AuthProperties {
    if (googleClientIds == null || googleClientIds.isEmpty()) {
      throw new IllegalArgumentException("plomba.auth.google-client-ids must be set");
    }
    if (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
      throw new IllegalArgumentException(
          "plomba.auth.jwt-secret (env JWT_SECRET) must be at least 32 bytes");
    }
  }
}
