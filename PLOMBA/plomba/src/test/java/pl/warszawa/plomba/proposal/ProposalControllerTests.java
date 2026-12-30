package pl.warszawa.plomba.proposal;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import pl.warszawa.plomba.report.Report;
import pl.warszawa.plomba.report.ReportRepository;
import pl.warszawa.plomba.report.ReportStatus;
import pl.warszawa.plomba.user.AppUser;
import pl.warszawa.plomba.user.Role;
import pl.warszawa.plomba.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProposalControllerTests {
  private static final String PATH = "/api/reports/{id}/proposals";
  private static final String VALID =
      """
      {"title":" Mural ","description":" Birds on the wall "}
      """;

  @Autowired MockMvc mvc;
  @Autowired UserRepository users;
  @Autowired ReportRepository reports;
  @Autowired ProposalRepository proposals;
  @Autowired JdbcTemplate db;
  @Autowired EntityManager entityManager;

  @Test
  void createsProposalLinkedToReport() throws Exception {
    var reporter = user("reporter");
    var artist = user("artist");
    var report = report(reporter, ReportStatus.OPEN_FOR_PROPOSALS);
    create(report, as(artist.getId(), Role.CITIZEN), VALID)
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").isNotEmpty())
        .andExpect(jsonPath("$.reportId").value(report.toString()))
        .andExpect(jsonPath("$.authorId").value(artist.getId().toString()))
        .andExpect(jsonPath("$.title").value("Mural"))
        .andExpect(jsonPath("$.description").value("Birds on the wall"))
        .andExpect(jsonPath("$.status").value("PENDING"));
    mvc.perform(get(PATH, report).with(as(reporter.getId(), Role.CITIZEN)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].title").value("Mural"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{}",
        "{\"title\":\" \",\"description\":\"Birds\"}",
        "{\"title\":\"Mural\"}",
        "{\"title\":\"Mural\",\"description\":\" \"}"
      })
  void rejectsMissingTitleOrDescription(String body) throws Exception {
    create(UUID.randomUUID(), as(UUID.randomUUID(), Role.CITIZEN), body)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PROPOSAL"));
  }

  @ParameterizedTest
  @EnumSource(
      value = ReportStatus.class,
      mode = EnumSource.Mode.EXCLUDE,
      names = {"OPEN_FOR_PROPOSALS", "REJECTED"})
  void rejectsProposalWhenReportIsNotOpen(ReportStatus status) throws Exception {
    var artist = user("artist");
    create(report(user("reporter"), status), as(artist.getId(), Role.CITIZEN), VALID)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("REPORT_NOT_OPEN_FOR_PROPOSALS"));
  }

  @Test
  void hidesUnknownAndRejectedReports() throws Exception {
    var artist = as(user("artist").getId(), Role.CITIZEN);
    var rejected = report(user("reporter"), ReportStatus.REJECTED);
    for (UUID id : new UUID[] {UUID.randomUUID(), rejected}) {
      create(id, artist, VALID)
          .andExpect(status().isNotFound())
          .andExpect(jsonPath("$.code").value("REPORT_NOT_FOUND"));
      mvc.perform(get(PATH, id).with(artist))
          .andExpect(status().isNotFound())
          .andExpect(jsonPath("$.code").value("REPORT_NOT_FOUND"));
    }
  }

  @ParameterizedTest
  @EnumSource(
      value = Role.class,
      names = {"ADMIN", "MANAGER"})
  void onlyCitizensCanPropose(Role role) throws Exception {
    create(UUID.randomUUID(), as(UUID.randomUUID(), role), VALID)
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
  }

  @Test
  void requiresLogin() throws Exception {
    mvc.perform(get(PATH, UUID.randomUUID()))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
    mvc.perform(post(PATH, UUID.randomUUID()).contentType("application/json").content(VALID))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
  }

  @Test
  void rejectsDeletedUser() throws Exception {
    create(UUID.randomUUID(), as(UUID.randomUUID(), Role.CITIZEN), VALID)
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
  }

  @Test
  void showsRejectedAndWithdrawnOnlyToAuthorAndStaff() throws Exception {
    var artist = user("artist");
    var report = report(user("reporter"), ReportStatus.OPEN_FOR_PROPOSALS);
    for (String status : new String[] {"PENDING", "REJECTED", "WITHDRAWN"}) {
      proposal(report, artist, status);
    }
    // A deleted author must not hide the proposal.
    proposal(report, null, "PENDING");
    expectTotal(report, as(UUID.randomUUID(), Role.CITIZEN), 2);
    expectTotal(report, as(artist.getId(), Role.CITIZEN), 4);
    expectTotal(report, as(UUID.randomUUID(), Role.MANAGER), 4);
    expectTotal(report, as(UUID.randomUUID(), Role.ADMIN), 4);
  }

  @Test
  void returnsOnlyThisReportInPages() throws Exception {
    var artist = user("artist");
    var report = report(user("reporter"), ReportStatus.OPEN_FOR_PROPOSALS);
    proposal(report, artist, "PENDING");
    proposal(report, artist, "ACCEPTED");
    proposal(report(artist, ReportStatus.OPEN_FOR_PROPOSALS), artist, "PENDING");
    mvc.perform(get(PATH + "?page=1&size=1", report).with(as(artist.getId(), Role.CITIZEN)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(1))
        .andExpect(jsonPath("$.totalElements").value(2))
        .andExpect(jsonPath("$.totalPages").value(2));
  }

  @ParameterizedTest
  @ValueSource(strings = {"page=-1", "size=0", "size=101"})
  void rejectsInvalidRange(String query) throws Exception {
    mvc.perform(
            get(PATH + "?" + query, UUID.randomUUID()).with(as(UUID.randomUUID(), Role.CITIZEN)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_PAGINATION"));
  }

  private ResultActions create(UUID report, RequestPostProcessor auth, String body)
      throws Exception {
    return mvc.perform(post(PATH, report).with(auth).contentType("application/json").content(body));
  }

  private void expectTotal(UUID report, RequestPostProcessor auth, int total) throws Exception {
    mvc.perform(get(PATH, report).with(auth))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(total));
  }

  private static RequestPostProcessor as(UUID user, Role role) {
    return jwt()
        .jwt(j -> j.subject(user.toString()))
        .authorities(new SimpleGrantedAuthority("ROLE_" + role));
  }

  private AppUser user(String name) {
    return users.saveAndFlush(new AppUser(name, name + "@example.org", name));
  }

  private UUID report(AppUser author, ReportStatus status) {
    var point =
        new GeometryFactory(new PrecisionModel(), 4326).createPoint(new Coordinate(21.1, 52.2));
    var id = reports.saveAndFlush(new Report(author, "Wall", point, "Wola")).getId();
    db.update("UPDATE reports SET status = ? WHERE id = ?", status.name(), id);
    entityManager.clear();
    return id;
  }

  private void proposal(UUID report, AppUser author, String status) {
    var saved =
        proposals.saveAndFlush(
            new Proposal(reports.getReferenceById(report), author, "Mural", "Birds"));
    db.update("UPDATE proposals SET status = ? WHERE id = ?", status, saved.getId());
    entityManager.clear();
  }
}
