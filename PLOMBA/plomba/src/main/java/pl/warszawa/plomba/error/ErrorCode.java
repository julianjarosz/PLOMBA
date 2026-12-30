package pl.warszawa.plomba.error;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
  INVALID_REPORT(HttpStatus.BAD_REQUEST, "Provide a description and valid latitude and longitude"),
  INVALID_PAGINATION(
      HttpStatus.BAD_REQUEST, "Page must be non-negative and size between 1 and 100"),
  INVALID_PROPOSAL(HttpStatus.BAD_REQUEST, "Provide a title and a description"),
  REPORT_NOT_FOUND(HttpStatus.NOT_FOUND, "Report not found"),
  REPORT_NOT_OPEN_FOR_PROPOSALS(HttpStatus.CONFLICT, "Report is not open for proposals"),
  TOKEN_REQUIRED(HttpStatus.BAD_REQUEST, "Token is required"),
  INVALID_GOOGLE_TOKEN(HttpStatus.UNAUTHORIZED, "Invalid Google ID token"),
  INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "Invalid refresh token"),
  REFRESH_TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "Refresh token expired"),
  AUTHENTICATION_REQUIRED(HttpStatus.UNAUTHORIZED, "Authentication is required"),
  INVALID_ACCESS_TOKEN(HttpStatus.UNAUTHORIZED, "Access token is invalid or expired"),
  USER_NOT_FOUND(HttpStatus.UNAUTHORIZED, "User no longer exists"),
  ACCESS_DENIED(HttpStatus.FORBIDDEN, "Access denied"),
  INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error");

  private final HttpStatus status;
  private final String message;

  ErrorCode(HttpStatus status, String message) {
    this.status = status;
    this.message = message;
  }

  public HttpStatus status() {
    return status;
  }

  public String message() {
    return message;
  }
}
