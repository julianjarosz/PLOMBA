package pl.warszawa.plomba.user;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleChangeRequestRepository extends JpaRepository<RoleChangeRequest, UUID> {

  boolean existsByUserIdAndStatus(UUID userId, RoleChangeRequestStatus status);

  @EntityGraph(attributePaths = {"user", "decidedBy"})
  List<RoleChangeRequest> findByUserIdOrderByCreatedAtDesc(UUID userId);

  @EntityGraph(attributePaths = {"user", "decidedBy"})
  List<RoleChangeRequest> findByStatusOrderByCreatedAtAsc(RoleChangeRequestStatus status);
}
