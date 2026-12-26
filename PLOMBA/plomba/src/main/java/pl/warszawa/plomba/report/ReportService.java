package pl.warszawa.plomba.report;

import java.util.Optional;
import java.util.UUID;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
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

  private static final GeometryFactory WGS84 = new GeometryFactory(new PrecisionModel(), 4326);

  @Transactional
  public ReportResponse create(UUID authorId, CreateReportRequest request) {
    if (request.description() == null
        || request.description().isBlank()
        || request.latitude() == null
        || !(Math.abs(request.latitude()) <= 90)
        || request.longitude() == null
        || !(Math.abs(request.longitude()) <= 180)) {
      throw new ApiException(ErrorCode.INVALID_REPORT);
    }
    var author =
        users.findById(authorId).orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
    var point = WGS84.createPoint(new Coordinate(request.longitude(), request.latitude()));
    return response(
        reports.save(new Report(author, request.description().strip(), point, request.district())));
  }

  public PageResponse<ReportResponse> list(
      Optional<UUID> author, boolean admin, int page, int size) {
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
            .orElseGet(
                () ->
                    admin
                        ? reports.findAll(request)
                        : reports.findByStatusNot(ReportStatus.REJECTED, request));
    return new PageResponse<>(
        result.map(ReportService::response).getContent(),
        page,
        size,
        result.getTotalElements(),
        result.getTotalPages());
  }

  public ReportResponse details(UUID id, String subject, boolean admin) {
    return reports
        .findById(id)
        .filter(
            report ->
                admin
                    || report.getStatus() != ReportStatus.REJECTED
                    || (report.getAuthor() != null
                        && report.getAuthor().getId().toString().equals(subject)))
        .map(ReportService::response)
        .orElseThrow(() -> new ApiException(ErrorCode.REPORT_NOT_FOUND));
  }

  private static ReportResponse response(Report report) {
    return new ReportResponse(
        report.getId(),
        report.getAuthor() == null ? null : report.getAuthor().getId(),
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
