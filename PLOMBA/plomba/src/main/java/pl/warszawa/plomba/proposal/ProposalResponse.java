package pl.warszawa.plomba.proposal;

import java.time.Instant;
import java.util.UUID;

public record ProposalResponse(
    UUID id,
    UUID reportId,
    UUID authorId,
    String title,
    String description,
    String status,
    Instant createdAt,
    Instant updatedAt) {}
