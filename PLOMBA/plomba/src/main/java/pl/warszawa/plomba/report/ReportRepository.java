package pl.warszawa.plomba.report;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, UUID> {
  Page<Report> findByStatusNot(ReportStatus status, Pageable pageable);

  Page<Report> findByAuthorId(UUID authorId, Pageable pageable);
}
