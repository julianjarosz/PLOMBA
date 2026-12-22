package pl.warszawa.plomba.report;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ReportControllerTests {
  @Autowired MockMvc mvc;

  @ParameterizedTest
  @ValueSource(
      strings = {
        "/api/reports",
        "/api/reports/00000000-0000-0000-0000-000000000001",
        "/api/me/reports"
      })
  void requiresLogin(String path) throws Exception {
    mvc.perform(get(path))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"page=-1", "size=0", "size=101"})
  void rejectsInvalidRange(String query) throws Exception {
    mvc.perform(get("/api/reports?" + query).with(jwt()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PAGINATION"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"/api/reports/not-a-uuid", "/api/reports?page=text"})
  void rejectsMalformedInput(String path) throws Exception {
    mvc.perform(get(path).with(jwt()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
  }

  @Test
  void rejectsDeletedUser() throws Exception {
    mvc.perform(
            get("/api/me/reports").with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString()))))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
  }
}
