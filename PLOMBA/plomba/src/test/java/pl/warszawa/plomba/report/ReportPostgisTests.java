package pl.warszawa.plomba.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import pl.warszawa.plomba.user.AppUser;
import pl.warszawa.plomba.user.UserRepository;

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
class ReportPostgisTests {
  @Autowired MockMvc mvc;
  @Autowired JdbcTemplate db;
  @Autowired UserRepository users;
  @Autowired ReportRepository reports;
  @Autowired EntityManager entityManager;

  @Test
  void savesAndReloadsSpatialReportWithAuthorAndPhotos() {
    var author = users.save(new AppUser("artist", "artist@example.org", "Artist"));
    var point =
        new GeometryFactory(new PrecisionModel(), 4326).createPoint(new Coordinate(21.1, 52.2));
    var report = new Report(author, "Wall", point, "Wola");
    report.addPhoto("wall.jpg");
    var id = reports.saveAndFlush(report).getId();
    entityManager.clear();

    var saved = reports.findById(id).orElseThrow();
    assertEquals("Artist", saved.getAuthor().getName());
    assertEquals("Wall", saved.getDescription());
    assertEquals("Wola", saved.getDistrict());
    assertEquals(ReportStatus.PUBLISHED, saved.getStatus());
    assertEquals(4326, saved.getLocation().getSRID());
    assertEquals(21.1, saved.getLocation().getX());
    assertEquals(52.2, saved.getLocation().getY());
    assertEquals("wall.jpg", saved.getPhotos().getFirst().getObjectKey());
  }

  @Test
  void deletingAccountPreservesRecordsWithoutAuthor() throws Exception {
    var user = users.saveAndFlush(new AppUser("removed", "removed@example.org", "Removed")).getId();
    var report = insert(user, "Wall", 0);
    db.update(
        "INSERT INTO proposals(report_id, author_id, title, description) VALUES (?, ?, 'Idea', 'Paint')",
        report,
        user);
    db.update(
        "INSERT INTO decisions(report_id, decided_by, outcome) VALUES (?, ?, 'APPROVED')",
        report,
        user);
    db.update("DELETE FROM users WHERE id = ?", user);
    assertEquals(
        1,
        db.queryForObject(
            "SELECT count(*) FROM proposals WHERE report_id = ? AND author_id IS NULL",
            Integer.class,
            report));
    assertEquals(
        1,
        db.queryForObject(
            "SELECT count(*) FROM decisions WHERE report_id = ? AND decided_by IS NULL",
            Integer.class,
            report));
    mvc.perform(get("/api/reports/{id}", report).with(jwt()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.authorId").isEmpty());
  }

  private UUID insert(UUID author, String description, int daysAgo) {
    return db.queryForObject(
        """
        INSERT INTO reports(author_id, description, location, created_at)
        VALUES (?, ?, ST_SetSRID(ST_Point(21.1,52.2),4326), now() - ? * interval '1 day')
        RETURNING id
        """,
        UUID.class,
        author,
        description,
        daysAgo);
  }

  @Test
  void readsPagesAndDetailsWithoutDuplicatingReports() throws Exception {
    var me = users.saveAndFlush(new AppUser("first", "first@example.org", "First")).getId();
    var other = users.saveAndFlush(new AppUser("second", "second@example.org", "Second")).getId();
    var auth = jwt().jwt(j -> j.subject(me.toString()));
    var old = insert(me, "Old", 2);
    var recent = insert(other, "Recent", 1);
    db.update(
        "INSERT INTO report_photos(report_id, object_key) VALUES (?, 'one.jpg'), (?, 'two.jpg')",
        recent,
        recent);
    mvc.perform(get("/api/reports").with(auth))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page").value(0))
        .andExpect(jsonPath("$.size").value(20))
        .andExpect(jsonPath("$.content.length()").value(2))
        .andExpect(jsonPath("$.content[0].id").value(recent.toString()));
    mvc.perform(get("/api/reports?page=1&size=1").with(auth))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalPages").value(2))
        .andExpect(jsonPath("$.content[0].id").value(old.toString()))
        .andExpect(jsonPath("$.content[0].photoKeys").isEmpty());
    mvc.perform(get("/api/me/reports?authorId=" + other).with(auth))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].authorId").value(me.toString()));
    mvc.perform(get("/api/me/reports?page=1&size=1").with(auth))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isEmpty())
        .andExpect(jsonPath("$.totalElements").value(1));
    mvc.perform(get("/api/reports/{id}", recent).with(auth))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.photoKeys.length()").value(2))
        .andExpect(jsonPath("$.latitude").value(52.2))
        .andExpect(jsonPath("$.longitude").value(21.1))
        .andExpect(jsonPath("$.status").value("PUBLISHED"));
    mvc.perform(get("/api/reports/{id}", UUID.randomUUID()).with(auth))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("REPORT_NOT_FOUND"));
  }
}
