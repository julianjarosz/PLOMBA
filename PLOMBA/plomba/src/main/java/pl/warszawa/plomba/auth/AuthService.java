package pl.warszawa.plomba.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.warszawa.plomba.auth.GoogleIdTokenVerifier.GoogleUser;
import pl.warszawa.plomba.user.AppUser;
import pl.warszawa.plomba.user.UserRepository;

@Service
public class AuthService {

  public static final String ISSUER = "plomba";

  private final GoogleIdTokenVerifier googleVerifier;
  private final UserRepository users;
  private final RefreshTokenRepository refreshTokens;
  private final JwtEncoder jwtEncoder;
  private final AuthProperties props;
  private final SecureRandom random = new SecureRandom();

  public AuthService(
      GoogleIdTokenVerifier googleVerifier,
      UserRepository users,
      RefreshTokenRepository refreshTokens,
      JwtEncoder jwtEncoder,
      AuthProperties props) {
    this.googleVerifier = googleVerifier;
    this.users = users;
    this.refreshTokens = refreshTokens;
    this.jwtEncoder = jwtEncoder;
    this.props = props;
  }

  @Transactional
  public AuthTokens loginWithGoogle(String googleIdToken) {
    GoogleUser google = googleVerifier.verify(googleIdToken);
    AppUser user =
        users
            .findByGoogleId(google.googleId())
            .map(
                existing -> {
                  existing.updateProfile(google.email(), google.name());
                  return existing;
                })
            .orElseGet(
                () -> users.save(new AppUser(google.googleId(), google.email(), google.name())));
    return issueTokens(user);
  }

  @Transactional
  public AuthTokens refresh(String rawRefreshToken) {
    RefreshToken token =
        refreshTokens
            .findByTokenHash(hash(rawRefreshToken))
            .orElseThrow(
                () ->
                    new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));
    refreshTokens.delete(token);
    if (token.isExpired(Instant.now())) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expired");
    }
    return issueTokens(token.getUser());
  }

  @Transactional
  public void logout(String rawRefreshToken) {
    refreshTokens.deleteByTokenHash(hash(rawRefreshToken));
  }

  @Scheduled(cron = "0 0 4 * * *")
  @Transactional
  public void purgeExpiredRefreshTokens() {
    refreshTokens.deleteExpired(Instant.now());
  }

  private AuthTokens issueTokens(AppUser user) {
    Instant now = Instant.now();
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .issuer(ISSUER)
            .subject(user.getId().toString())
            .issuedAt(now)
            .expiresAt(now.plus(props.accessTokenTtl()))
            .claim("email", user.getEmail())
            .claim("roles", List.of(user.getRole().name()))
            .build();
    String accessToken =
        jwtEncoder
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();

    byte[] bytes = new byte[32];
    random.nextBytes(bytes);
    String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    refreshTokens.save(
        new RefreshToken(hash(refreshToken), user, now.plus(props.refreshTokenTtl())));

    return new AuthTokens(accessToken, refreshToken, props.accessTokenTtl().toSeconds(), "Bearer");
  }

  static String hash(String value) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  public record AuthTokens(
      String accessToken, String refreshToken, long expiresIn, String tokenType) {}
}
