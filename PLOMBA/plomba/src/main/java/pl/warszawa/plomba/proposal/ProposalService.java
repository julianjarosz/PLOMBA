package pl.warszawa.plomba.proposal;

import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warszawa.plomba.error.ApiException;
import pl.warszawa.plomba.error.ErrorCode;
import pl.warszawa.plomba.pagination.PageResponse;
import pl.warszawa.plomba.report.ReportRepository;
import pl.warszawa.plomba.report.ReportStatus;
import pl.warszawa.plomba.user.Role;
import pl.warszawa.plomba.user.UserRepository;

@Service
@Transactional(readOnly = true)
public class ProposalService {
  private final ProposalRepository proposals;
  private final ReportRepository reports;
  private final UserRepository users;

  public ProposalService(
      ProposalRepository proposals, ReportRepository reports, UserRepository users) {
    this.proposals = proposals;
    this.reports = reports;
    this.users = users;
  }

  @Transactional
  public ProposalResponse create(UUID reportId, UUID authorId, CreateProposalRequest request) {
    if (request.title() == null
        || request.title().isBlank()
        || request.description() == null
        || request.description().isBlank()) {
      throw new ApiException(ErrorCode.INVALID_PROPOSAL);
    }
    var author =
        users.findById(authorId).orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
    // The lock keeps the report open until the proposal is saved.
    var report =
        reports
            .findWithLockById(reportId)
            .filter(r -> r.isVisibleTo(authorId.toString(), false))
            .orElseThrow(() -> new ApiException(ErrorCode.REPORT_NOT_FOUND));
    if (report.getStatus() != ReportStatus.OPEN_FOR_PROPOSALS) {
      throw new ApiException(ErrorCode.REPORT_NOT_OPEN_FOR_PROPOSALS);
    }
    return response(
        proposals.save(
            new Proposal(report, author, request.title().strip(), request.description().strip())));
  }

  public PageResponse<ProposalResponse> list(
      UUID reportId, UUID viewerId, Role viewerRole, int page, int size) {
    if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE)
      throw new ApiException(ErrorCode.INVALID_PAGINATION);
    reports
        .findById(reportId)
        .filter(r -> r.isVisibleTo(viewerId.toString(), viewerRole == Role.ADMIN))
        .orElseThrow(() -> new ApiException(ErrorCode.REPORT_NOT_FOUND));
    var request = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
    var result =
        viewerRole == Role.CITIZEN
            ? proposals.findVisibleByReportId(reportId, viewerId, request)
            : proposals.findByReportId(reportId, request);
    return new PageResponse<>(
        result.map(ProposalService::response).getContent(),
        page,
        size,
        result.getTotalElements(),
        result.getTotalPages());
  }

  private static ProposalResponse response(Proposal proposal) {
    return new ProposalResponse(
        proposal.getId(),
        proposal.getReport().getId(),
        proposal.getAuthor() == null ? null : proposal.getAuthor().getId(),
        proposal.getTitle(),
        proposal.getDescription(),
        proposal.getStatus().name(),
        proposal.getCreatedAt(),
        proposal.getUpdatedAt());
  }
}
