package pl.warszawa.plomba.report;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface ReportRepository extends JpaRepository<Report, UUID> {
  Page<Report> findByStatusNot(ReportStatus status, Pageable pageable);

  Page<Report> findByStatus(ReportStatus status, Pageable pageable);

  Page<Report> findByAuthorId(UUID authorId, Pageable pageable);

  @Lock(LockModeType.PESSIMISTIC_READ)
  Optional<Report> findWithLockById(UUID id);
}
