package pl.warszawa.plomba.proposal;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import pl.warszawa.plomba.report.Report;
import pl.warszawa.plomba.user.AppUser;

@Entity
@Table(name = "proposals")
public class Proposal {
  @Id @GeneratedValue private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "report_id")
  private Report report;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "author_id")
  private AppUser author;

  @Column(nullable = false)
  private String title;

  @Column(nullable = false)
  private String description;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ProposalStatus status = ProposalStatus.PENDING;

  @Column(nullable = false, updatable = false)
  private Instant createdAt = Instant.now();

  @Column(nullable = false)
  private Instant updatedAt = createdAt;

  protected Proposal() {}

  public Proposal(Report report, AppUser author, String title, String description) {
    this.report = report;
    this.author = author;
    this.title = title;
    this.description = description;
  }

  public UUID getId() {
    return id;
  }

  public Report getReport() {
    return report;
  }

  public AppUser getAuthor() {
    return author;
  }

  public String getTitle() {
    return title;
  }

  public String getDescription() {
    return description;
  }

  public ProposalStatus getStatus() {
    return status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
