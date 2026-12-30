package pl.warszawa.plomba.proposal;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import pl.warszawa.plomba.user.AppUser;
import pl.warszawa.plomba.user.UserRepository;

/** Runs the endpoints against the real schema from Flyway. */
@SpringBootTest(
    properties = {
      "spring.datasource.url=${REPORT_TEST_URL}",
      "spring.datasource.username=${REPORT_TEST_USER}",
      "spring.datasource.password=${REPORT_TEST_PASSWORD}",
      "spring.flyway.enabled=true",
      "spring.jpa.hibernate.ddl-auto=validate"
    })
@EnabledIfEnvironmentVariable(named = "REPORT_TEST_URL", matches = "jdbc:postgresql:.+")
@AutoConfigureMockMvc
@Transactional
class ProposalPostgisTests {
  private static final String PATH = "/api/reports/{id}/proposals";

  @Autowired MockMvc mvc;
  @Autowired JdbcTemplate db;
  @Autowired UserRepository users;

  @Test
  void createsAndListsProposalsNewestFirst() throws Exception {
    var artist = users.saveAndFlush(new AppUser("artist", "artist@example.org", "Artist")).getId();
    var auth =
        jwt()
            .jwt(j -> j.subject(artist.toString()))
            .authorities(new SimpleGrantedAuthority("ROLE_CITIZEN"));
    var report =
        db.queryForObject(
            """
            INSERT INTO reports(author_id, description, location, status)
            VALUES (?, 'Wall', ST_SetSRID(ST_Point(21.1,52.2),4326), 'OPEN_FOR_PROPOSALS')
            RETURNING id
            """,
            UUID.class,
            artist);
    db.update(
        """
        INSERT INTO proposals(report_id, author_id, title, description, created_at)
        VALUES (?, NULL, 'Old', 'Mosaic', now() - interval '1 day')
        """,
        report);
    mvc.perform(
            post(PATH, report)
                .with(auth)
                .contentType("application/json")
                .content("{\"title\":\"New\",\"description\":\"Mural\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("PENDING"));
    mvc.perform(get(PATH, report).with(auth))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(2))
        .andExpect(jsonPath("$.content[0].title").value("New"))
        .andExpect(jsonPath("$.content[0].authorId").value(artist.toString()))
        .andExpect(jsonPath("$.content[1].title").value("Old"))
        .andExpect(jsonPath("$.content[1].authorId").isEmpty());
  }
}
