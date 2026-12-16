package pl.warszawa.plomba;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class MeControllerTests {

  @Autowired MockMvc mockMvc;

  @Test
  void helloIsPublic() throws Exception {
    mockMvc.perform(get("/hello")).andExpect(status().isOk());
  }

  @Test
  void meWithoutTokenReturns401() throws Exception {
    mockMvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
  }

  @Test
  void meWithTokenReturnsUserData() throws Exception {
    mockMvc
        .perform(
            get("/api/me")
                .with(
                    jwt()
                        .jwt(
                            j ->
                                j.subject("123")
                                    .claim("email", "test@pw.edu.pl")
                                    .claim("name", "Test User"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.googleId").value("123"))
        .andExpect(jsonPath("$.email").value("test@pw.edu.pl"));
  }
}
