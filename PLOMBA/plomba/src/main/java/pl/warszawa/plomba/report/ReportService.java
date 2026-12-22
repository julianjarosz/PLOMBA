package pl.warszawa.plomba.report;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warszawa.plomba.error.ApiException;
import pl.warszawa.plomba.error.ErrorCode;
import pl.warszawa.plomba.pagination.PageResponse;
import pl.warszawa.plomba.user.UserRepository;

@Service
@Transactional(readOnly = true)
public class ReportService {
  private final ReportRepository reports;
  private final UserRepository users;

  public ReportService(ReportRepository reports, UserRepository users) {
    this.reports = reports;
    this.users = users;
  }

  public PageResponse<ReportResponse> list(Optional<UUID> author, int page, int size) {
    if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE)
      throw new ApiException(ErrorCode.INVALID_PAGINATION);
    var request = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
    var result =
        author
            .map(
                id -> {
                  if (!users.existsById(id)) throw new ApiException(ErrorCode.USER_NOT_FOUND);
                  return reports.findByAuthorId(id, request);
                })
            .orElseGet(() -> reports.findAll(request));
    return new PageResponse<>(
        result.map(ReportService::response).getContent(),
        page,
        size,
        result.getTotalElements(),
        result.getTotalPages());
  }

  public ReportResponse details(UUID id) {
    return reports
        .findById(id)
        .map(ReportService::response)
        .orElseThrow(() -> new ApiException(ErrorCode.REPORT_NOT_FOUND));
  }

  private static ReportResponse response(Report report) {
    return new ReportResponse(
        report.getId(),
        report.getAuthor().getId(),
        report.getDescription(),
        report.getLocation().getY(),
        report.getLocation().getX(),
        report.getDistrict(),
        report.getStatus().name(),
        report.getCreatedAt(),
        report.getUpdatedAt(),
        report.getPhotos().stream().map(ReportPhoto::getObjectKey).toList());
  }
}
