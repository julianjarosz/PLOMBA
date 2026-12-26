package pl.warszawa.plomba.report;

public record CreateReportRequest(
    String description, Double latitude, Double longitude, String district) {}
