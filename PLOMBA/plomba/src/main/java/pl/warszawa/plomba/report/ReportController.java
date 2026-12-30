package pl.warszawa.plomba.report;

import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.warszawa.plomba.pagination.PageResponse;

@RestController
public class ReportController {
  private final ReportService reports;

  public ReportController(ReportService reports) {
    this.reports = reports;
  }

  private static boolean isAdmin(Authentication authentication) {
    return authentication.getAuthorities().stream()
        .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
  }

  @PostMapping("/api/reports")
  @ResponseStatus(HttpStatus.CREATED)
  public ReportResponse create(
      @AuthenticationPrincipal Jwt jwt, @RequestBody CreateReportRequest request) {
    return reports.create(UUID.fromString(jwt.getSubject()), request);
  }

  @GetMapping("/api/reports")
  public PageResponse<ReportResponse> all(
      Authentication authentication,
      @RequestParam(required = false) ReportStatus status,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return reports.list(Optional.ofNullable(status), isAdmin(authentication), page, size);
  }

  @GetMapping("/api/me/reports")
  public PageResponse<ReportResponse> mine(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    UUID author = UUID.fromString(jwt.getSubject());
    return reports.listByAuthor(author, page, size);
  }

  @GetMapping("/api/reports/{id}")
  public ReportResponse details(@PathVariable UUID id, Authentication authentication) {
    return reports.details(id, authentication.getName(), isAdmin(authentication));
  }
}
