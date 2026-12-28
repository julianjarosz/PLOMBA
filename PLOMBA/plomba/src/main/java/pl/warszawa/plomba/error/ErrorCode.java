package pl.warszawa.plomba.error;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
  INVALID_REPORT(HttpStatus.BAD_REQUEST, "Provide a description and valid latitude and longitude"),
  INVALID_PAGINATION(
      HttpStatus.BAD_REQUEST, "Page must be non-negative and size between 1 and 100"),
  REPORT_NOT_FOUND(HttpStatus.NOT_FOUND, "Report not found"),
  TOKEN_REQUIRED(HttpStatus.BAD_REQUEST, "Token is required"),
  INVALID_GOOGLE_TOKEN(HttpStatus.UNAUTHORIZED, "Invalid Google ID token"),
  INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "Invalid refresh token"),
  REFRESH_TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "Refresh token expired"),
  AUTHENTICATION_REQUIRED(HttpStatus.UNAUTHORIZED, "Authentication is required"),
  INVALID_ACCESS_TOKEN(HttpStatus.UNAUTHORIZED, "Access token is invalid or expired"),
  USER_NOT_FOUND(HttpStatus.UNAUTHORIZED, "User no longer exists"),
  ACCESS_DENIED(HttpStatus.FORBIDDEN, "Access denied"),
  ROLE_REQUEST_INVALID(
      HttpStatus.BAD_REQUEST,
      "requestedRole is required and reason must be at most 1000 characters"),
  ROLE_ALREADY_ASSIGNED(HttpStatus.CONFLICT, "User already has the requested role"),
  ROLE_REQUEST_ALREADY_PENDING(
      HttpStatus.CONFLICT, "User already has a pending role change request"),
  ROLE_REQUEST_NOT_FOUND(HttpStatus.NOT_FOUND, "Role change request not found"),
  ROLE_REQUEST_ALREADY_DECIDED(HttpStatus.CONFLICT, "Role change request has already been decided"),
  CANNOT_DECIDE_OWN_REQUEST(
      HttpStatus.FORBIDDEN, "Admins cannot decide their own role change requests"),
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
