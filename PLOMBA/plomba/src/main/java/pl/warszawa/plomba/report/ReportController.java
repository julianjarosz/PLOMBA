package pl.warszawa.plomba.report;

import java.util.Optional;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.warszawa.plomba.pagination.PageResponse;

@RestController
public class ReportController {
  private final ReportService reports;

  public ReportController(ReportService reports) {
    this.reports = reports;
  }

  @GetMapping("/api/reports")
  public PageResponse<ReportResponse> all(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
    return reports.list(Optional.empty(), page, size);
  }

  @GetMapping("/api/me/reports")
  public PageResponse<ReportResponse> mine(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    UUID author = UUID.fromString(jwt.getSubject());
    return reports.list(Optional.of(author), page, size);
  }

  @GetMapping("/api/reports/{id}")
  public ReportResponse details(@PathVariable UUID id) {
    return reports.details(id);
  }
}
