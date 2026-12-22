package pl.warszawa.plomba.report;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "report_photos")
public class ReportPhoto {
  @Id @GeneratedValue private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "report_id")
  private Report report;

  @Column(nullable = false, unique = true)
  private String objectKey;

  @Column(nullable = false, updatable = false)
  private Instant createdAt = Instant.now();

  protected ReportPhoto() {}

  ReportPhoto(Report report, String objectKey) {
    this.report = report;
    this.objectKey = objectKey;
  }

  public UUID getId() {
    return id;
  }

  public Report getReport() {
    return report;
  }

  public String getObjectKey() {
    return objectKey;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
