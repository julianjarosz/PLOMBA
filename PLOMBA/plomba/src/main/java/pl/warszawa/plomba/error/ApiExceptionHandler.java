package pl.warszawa.plomba.error;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  @ExceptionHandler(Exception.class)
  ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
    log.error("Unexpected error", ex);
    return toResponse(new ApiException(ErrorCode.INTERNAL_ERROR, ex));
  }

  @ExceptionHandler(AuthenticationException.class)
  ResponseEntity<ProblemDetail> handleAuthentication(AuthenticationException ex) {
    ErrorCode code =
        ex instanceof InvalidBearerTokenException
            ? ErrorCode.INVALID_ACCESS_TOKEN
            : ErrorCode.AUTHENTICATION_REQUIRED;
    return toResponse(new ApiException(code));
  }

  @ExceptionHandler(AccessDeniedException.class)
  ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex) {
    return toResponse(new ApiException(ErrorCode.ACCESS_DENIED));
  }

  @Override
  protected ResponseEntity<Object> createResponseEntity(
      Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
    if (body instanceof ProblemDetail problem && !hasCode(problem)) {
      HttpStatus status = HttpStatus.resolve(statusCode.value());
      problem.setProperty("code", status != null ? status.name() : "ERROR");
    }
    return super.createResponseEntity(body, headers, statusCode, request);
  }

  static ResponseEntity<ProblemDetail> toResponse(ApiException ex) {
    return ResponseEntity.status(ex.getStatusCode()).body(ex.getBody());
  }

  private static boolean hasCode(ProblemDetail problem) {
    return problem.getProperties() != null && problem.getProperties().containsKey("code");
  }
}
