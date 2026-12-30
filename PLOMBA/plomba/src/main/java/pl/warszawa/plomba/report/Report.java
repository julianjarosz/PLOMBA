package pl.warszawa.plomba.report;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Point;
import pl.warszawa.plomba.user.AppUser;

@Entity
@Table(name = "reports")
public class Report {
  @Id @GeneratedValue private UUID id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "author_id")
  private AppUser author;

  @Column(nullable = false)
  private String description;

  @JdbcTypeCode(SqlTypes.GEOGRAPHY)
  @Column(nullable = false, columnDefinition = "geography")
  private Point location;

  private String district;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ReportStatus status = ReportStatus.PUBLISHED;

  @Column(nullable = false, updatable = false)
  private Instant createdAt = Instant.now();

  @Column(nullable = false)
  private Instant updatedAt = createdAt;

  @OneToMany(mappedBy = "report", cascade = CascadeType.PERSIST)
  @OrderBy("createdAt ASC, id ASC")
  @BatchSize(size = 100)
  private List<ReportPhoto> photos = new ArrayList<>();

  protected Report() {}

  public Report(AppUser author, String description, Point location, String district) {
    this.author = author;
    this.description = description;
    this.location = location;
    this.district = district;
  }

  public void addPhoto(String objectKey) {
    photos.add(new ReportPhoto(this, objectKey));
  }

  /** Rejected reports are visible only to their author and administrators. */
  public boolean isVisibleTo(String subject, boolean admin) {
    return admin
        || status != ReportStatus.REJECTED
        || (author != null && author.getId().toString().equals(subject));
  }

  public UUID getId() {
    return id;
  }

  public AppUser getAuthor() {
    return author;
  }

  public String getDescription() {
    return description;
  }

  public Point getLocation() {
    return location;
  }

  public String getDistrict() {
    return district;
  }

  public ReportStatus getStatus() {
    return status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public List<ReportPhoto> getPhotos() {
    return List.copyOf(photos);
  }
}
