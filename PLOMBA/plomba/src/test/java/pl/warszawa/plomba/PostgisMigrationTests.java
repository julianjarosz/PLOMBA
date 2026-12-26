package pl.warszawa.plomba;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

// Use an empty, disposable PostgreSQL database with PostGIS packages installed.
@EnabledIfEnvironmentVariable(named = "MIGRATION_TEST_URL", matches = "jdbc:postgresql:.+")
class PostgisMigrationTests {
  @Test
  void upgradeFromV1PreservesUsersAndSupportsSpatialQueries() throws SQLException {
    var url = System.getenv("MIGRATION_TEST_URL");
    var user = System.getenv("MIGRATION_TEST_USER");
    var password = System.getenv("MIGRATION_TEST_PASSWORD");
    Flyway.configure().dataSource(url, user, password).target("1").load().migrate();
    try (var connection = DriverManager.getConnection(url, user, password);
        var sql = connection.createStatement()) {
      sql.execute(
          """
          INSERT INTO users (id, google_id, email, role, created_at)
          VALUES (gen_random_uuid(), 'migration-test', 'migration@example.org', 'CITIZEN', now())
          """);
      var flyway = Flyway.configure().dataSource(url, user, password).target("2").load();
      assertEquals(1, flyway.migrate().migrationsExecuted);
      assertEquals(0, flyway.migrate().migrationsExecuted);
      sql.execute(
          """
          INSERT INTO reports (author_id, description, location)
          SELECT id, 'Wall', ST_SetSRID(ST_Point(21, 52), 4326)
          FROM users WHERE google_id = 'migration-test'
          """);
      try (var result =
          sql.executeQuery(
              """
          SELECT count(*) FROM reports
          WHERE status = 'PUBLISHED'
            AND ST_DWithin(location, 'SRID=4326;POINT(21 52.001)'::geography, 150)
          """)) {
        assertTrue(result.next());
        assertEquals(1, result.getInt(1));
      }
      sql.execute(
          "INSERT INTO report_photos (report_id, object_key) SELECT id, 'photo.jpg' FROM reports");
      fails(sql, "23514", "UPDATE reports SET status='COMPLETED'");
      fails(
          sql,
          "23514",
          """
          INSERT INTO decisions (report_id, decided_by, outcome, reason)
          SELECT id, author_id, 'REJECTED', '  ' FROM reports
          """);
      sql.execute("UPDATE reports SET status='OPEN_FOR_PROPOSALS'");
      sql.execute(
          "INSERT INTO proposals (report_id, author_id, title, description) SELECT id, author_id, 'Art', 'Mural' FROM reports");
      sql.execute(
          "INSERT INTO decisions (proposal_id, decided_by, outcome) SELECT id, author_id, 'APPROVED' FROM proposals");
      sql.execute(
          "INSERT INTO audit_logs (actor_id, action, entity_type, entity_id) SELECT decided_by, 'CREATE', 'DECISION', id FROM decisions");
      var error =
          assertThrows(
              SQLException.class,
              () ->
                  sql.execute(
                      "INSERT INTO decisions (report_id, proposal_id, decided_by, outcome) SELECT report_id, id, author_id, 'APPROVED' FROM proposals"));
      assertEquals("23514", error.getSQLState());
      sql.execute(
          """
          INSERT INTO proposals (report_id, author_id, title, description)
          SELECT id, author_id, 'Alternative', 'Mosaic' FROM reports
          """);
      assertEquals(
          1,
          sql.executeUpdate(
              "UPDATE proposals SET status='ACCEPTED' WHERE title='Art' AND status='PENDING'"));
      sql.execute("UPDATE reports SET status='AWAITING_REALIZATION'");
      fails(sql, "23505", "UPDATE proposals SET status='ACCEPTED' WHERE title='Alternative'");
      sql.execute("UPDATE proposals SET status='WITHDRAWN' WHERE title='Art'");
      sql.execute("UPDATE reports SET status='OPEN_FOR_PROPOSALS'");
      sql.execute("UPDATE proposals SET status='ACCEPTED' WHERE title='Alternative'");
      sql.execute("UPDATE reports SET status='AWAITING_REALIZATION'");
      for (String type : new String[] {"VISUALIZATION", "COMPLETION"}) {
        assertEquals(
            2,
            sql.executeUpdate(
                """
                INSERT INTO proposal_photos (proposal_id, photo_type, object_key)
                SELECT id, '%1$s', '%1$s-' || n || '.jpg'
                FROM proposals CROSS JOIN generate_series(1, 2) AS n WHERE status='ACCEPTED'
                """
                    .formatted(type)));
      }
      fails(
          sql,
          "23514",
          """
          INSERT INTO proposal_photos (proposal_id, photo_type, object_key)
          SELECT id, 'UNKNOWN', 'invalid.jpg' FROM proposals WHERE status='ACCEPTED'
          """);
      for (int attempt = 1; attempt <= 2; attempt++) {
        assertEquals(
            1,
            sql.executeUpdate(
                "UPDATE proposals SET status='AWAITING_VERIFICATION' WHERE status='ACCEPTED'"));
        sql.execute("UPDATE reports SET status='AWAITING_VERIFICATION'");
        if (attempt == 1) {
          sql.execute("UPDATE proposals SET status='ACCEPTED' WHERE title='Alternative'");
          sql.execute("UPDATE reports SET status='AWAITING_REALIZATION'");
        }
      }
      sql.execute("UPDATE proposals SET status='COMPLETED' WHERE title='Alternative'");
      sql.execute("UPDATE reports SET status='COMPLETED'");
      fails(sql, "23514", "UPDATE reports SET status='REJECTED'");
      fails(sql, "23514", "UPDATE proposals SET status='PENDING' WHERE title='Alternative'");
    }
  }

  private static void fails(Statement sql, String state, String query) {
    assertEquals(state, assertThrows(SQLException.class, () -> sql.execute(query)).getSQLState());
  }
}
