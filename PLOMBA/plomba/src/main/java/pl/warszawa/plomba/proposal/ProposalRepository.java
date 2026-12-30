package pl.warszawa.plomba.proposal;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProposalRepository extends JpaRepository<Proposal, UUID> {
  Page<Proposal> findByReportId(UUID reportId, Pageable pageable);

  /** Rejected and withdrawn proposals are visible only to their author. */
  @Query(
      """
      SELECT p FROM Proposal p
      WHERE p.report.id = :reportId
        AND (p.status NOT IN (ProposalStatus.REJECTED, ProposalStatus.WITHDRAWN)
             OR p.author.id = :viewerId)
      """)
  Page<Proposal> findVisibleByReportId(UUID reportId, UUID viewerId, Pageable pageable);
}
