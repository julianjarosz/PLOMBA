package pl.warszawa.plomba.auth;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.warszawa.plomba.auth.GoogleIdTokenVerifier.GoogleUser;
import pl.warszawa.plomba.error.ApiException;
import pl.warszawa.plomba.error.ErrorCode;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTests {

  @Autowired MockMvc mockMvc;

  @MockitoBean GoogleIdTokenVerifier googleVerifier;

  @BeforeEach
  void setUp() {
    when(googleVerifier.verify("google-token"))
        .thenReturn(new GoogleUser("google-ctrl", "ola@pw.edu.pl", "Ola"));
  }

  @Test
  void googleLoginIsPublicAndReturnsTokens() throws Exception {
    mockMvc
        .perform(
            post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idToken\":\"google-token\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").isNotEmpty())
        .andExpect(jsonPath("$.refreshToken").isNotEmpty())
        .andExpect(jsonPath("$.tokenType").value("Bearer"))
        .andExpect(jsonPath("$.expiresIn").value(900));
  }

  @Test
  void missingTokenReturns400() throws Exception {
    mockMvc
        .perform(post("/api/auth/google").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("TOKEN_REQUIRED"));
  }

  @Test
  void unknownRefreshTokenReturns401() throws Exception {
    mockMvc
        .perform(
            post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"nope\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
  }

  @Test
  void invalidGoogleTokenReturns401WithCode() throws Exception {
    when(googleVerifier.verify("bad-token"))
        .thenThrow(new ApiException(ErrorCode.INVALID_GOOGLE_TOKEN));

    mockMvc
        .perform(
            post("/api/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idToken\":\"bad-token\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("INVALID_GOOGLE_TOKEN"))
        .andExpect(jsonPath("$.detail").value("Invalid Google ID token"))
        .andExpect(jsonPath("$.instance").value("/api/auth/google"));
  }

  @Test
  void malformedJsonReturns400WithCode() throws Exception {
    mockMvc
        .perform(post("/api/auth/google").contentType(MediaType.APPLICATION_JSON).content("{"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
  }
}
