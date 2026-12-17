package pl.warszawa.plomba;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.warszawa.plomba.auth.GoogleIdTokenVerifier;
import pl.warszawa.plomba.auth.GoogleIdTokenVerifier.GoogleUser;

@SpringBootTest
@AutoConfigureMockMvc
class MeControllerTests {

  @Autowired MockMvc mockMvc;
  @Autowired SecretKey jwtSigningKey;

  @MockitoBean GoogleIdTokenVerifier googleVerifier;

  @Test
  void helloIsPublic() throws Exception {
    mockMvc.perform(get("/hello")).andExpect(status().isOk());
  }

  @Test
  void meWithoutTokenReturns401() throws Exception {
    mockMvc
        .perform(get("/api/me"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"))
        .andExpect(header().exists("WWW-Authenticate"));
  }

  @Test
  void meWithAccessTokenFromLoginReturnsUserWithRole() throws Exception {
    when(googleVerifier.verify("google-token"))
        .thenReturn(new GoogleUser("google-me", "me@pw.edu.pl", "Me"));

    String body =
        mockMvc
            .perform(
                post("/api/auth/google")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"idToken\":\"google-token\"}"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    String accessToken = JsonPath.read(body, "$.accessToken");

    mockMvc
        .perform(get("/api/me").header("Authorization", "Bearer " + accessToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value("me@pw.edu.pl"))
        .andExpect(jsonPath("$.role").value("CITIZEN"));
  }

  @Test
  void tokenSignedWithAnotherKeyIsRejected() throws Exception {
    var otherKey =
        new SecretKeySpec(
            "another-secret-that-is-at-least-32-bytes!!".getBytes(StandardCharsets.UTF_8),
            "HmacSHA256");
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .issuer("plomba")
            .subject("00000000-0000-0000-0000-000000000000")
            .expiresAt(Instant.now().plusSeconds(600))
            .claim("roles", List.of("ADMIN"))
            .build();
    String forged =
        NimbusJwtEncoder.withSecretKey(otherKey)
            .build()
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();

    mockMvc
        .perform(get("/api/me").header("Authorization", "Bearer " + forged))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("INVALID_ACCESS_TOKEN"));
  }

  @Test
  void tokenForUnknownUserReturnsUserNotFound() throws Exception {
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .issuer("plomba")
            .subject(UUID.randomUUID().toString())
            .expiresAt(Instant.now().plusSeconds(600))
            .claim("roles", List.of("CITIZEN"))
            .build();
    String token =
        NimbusJwtEncoder.withSecretKey(jwtSigningKey)
            .build()
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();

    mockMvc
        .perform(get("/api/me").header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
  }
}
