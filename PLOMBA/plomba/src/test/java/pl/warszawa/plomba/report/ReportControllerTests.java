package pl.warszawa.plomba.report;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import pl.warszawa.plomba.user.AppUser;
import pl.warszawa.plomba.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
class ReportControllerTests {
  @Autowired MockMvc mvc;
  @Autowired UserRepository users;
  @Autowired JdbcTemplate db;
  @Autowired jakarta.persistence.EntityManager entityManager;

  @Test
  void validatesNewReport() throws Exception {
    mvc.perform(post("/api/reports")).andExpect(status().isUnauthorized());
    var auth = jwt().jwt(j -> j.subject(UUID.randomUUID().toString()));
    for (String body :
        new String[] {
          "{}",
          """
      {"description":" ","latitude":52,"longitude":21}
      """,
          """
      {"description":"Wall","latitude":91,"longitude":21}
      """,
          """
      {"description":"Wall","latitude":52,"longitude":-181}
      """
        }) {
      mvc.perform(post("/api/reports").with(auth).contentType("application/json").content(body))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.code").value("INVALID_REPORT"));
    }
  }

  @Test
  @Transactional
  void createsReportAndRestrictsRejectedReports() throws Exception {
    var id = users.saveAndFlush(new AppUser("owner", "owner@example.org", "Owner")).getId();
    var owner = jwt().jwt(j -> j.subject(id.toString()));
    var admin = jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    mvc.perform(
            post("/api/reports")
                .with(owner)
                .contentType("application/json")
                .content(
                    """
      {"description":"Wall","latitude":52.2,"longitude":21.1,"district":"Wola"}
      """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.authorId").value(id.toString()))
        .andExpect(jsonPath("$.status").value("PUBLISHED"));
    entityManager.flush();
    entityManager.clear();
    var report = db.queryForObject("SELECT id FROM reports WHERE author_id = ?", UUID.class, id);
    db.update("UPDATE reports SET status = 'REJECTED' WHERE id = ?", report);
    mvc.perform(get("/api/reports").with(owner)).andExpect(jsonPath("$.totalElements").value(0));
    mvc.perform(get("/api/me/reports").with(owner)).andExpect(jsonPath("$.totalElements").value(1));
    mvc.perform(get("/api/reports").with(admin)).andExpect(jsonPath("$.totalElements").value(1));
    mvc.perform(get("/api/reports?status=REJECTED").with(owner))
        .andExpect(jsonPath("$.totalElements").value(0));
    mvc.perform(get("/api/reports?status=REJECTED").with(admin))
        .andExpect(jsonPath("$.totalElements").value(1));
    mvc.perform(get("/api/reports/{id}", report).with(jwt())).andExpect(status().isNotFound());
    mvc.perform(get("/api/reports/{id}", report).with(owner)).andExpect(status().isOk());
    mvc.perform(get("/api/reports/{id}", report).with(admin)).andExpect(status().isOk());
  }

  @Test
  @Transactional
  void filtersReportsByStatus() throws Exception {
    var owner = users.saveAndFlush(new AppUser("owner", "owner@example.org", "Owner")).getId();
    var auth = jwt().jwt(j -> j.subject(owner.toString()));
    for (int i = 0; i < 2; i++) {
      mvc.perform(
          post("/api/reports")
              .with(auth)
              .contentType("application/json")
              .content("{\"description\":\"Wall\",\"latitude\":52.2,\"longitude\":21.1}"));
    }
    entityManager.flush();
    entityManager.clear();
    var open = db.queryForList("SELECT id FROM reports", UUID.class).getFirst();
    db.update("UPDATE reports SET status = 'OPEN_FOR_PROPOSALS' WHERE id = ?", open);
    mvc.perform(get("/api/reports?status=OPEN_FOR_PROPOSALS").with(auth))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].id").value(open.toString()));
  }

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
  @ValueSource(
      strings = {"/api/reports/not-a-uuid", "/api/reports?page=text", "/api/reports?status=OPEN"})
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
