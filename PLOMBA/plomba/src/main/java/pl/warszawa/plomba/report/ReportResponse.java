package pl.warszawa.plomba.report;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReportResponse(
    UUID id,
    UUID authorId,
    String description,
    double latitude,
    double longitude,
    String district,
    String status,
    Instant createdAt,
    Instant updatedAt,
    List<String> photoKeys) {}
