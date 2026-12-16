package pl.warszawa.plomba.auth;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

  Optional<RefreshToken> findByTokenHash(String tokenHash);

  @Modifying
  @Query("delete from RefreshToken t where t.tokenHash = :hash")
  int deleteByTokenHash(String hash);

  @Modifying
  @Query("delete from RefreshToken t where t.expiresAt <= :now")
  int deleteExpired(Instant now);
}
