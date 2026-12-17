package pl.warszawa.plomba.error;

import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class ApiException extends ErrorResponseException {

  private final ErrorCode code;

  public ApiException(ErrorCode code) {
    this(code, null);
  }

  public ApiException(ErrorCode code, Throwable cause) {
    super(code.status(), problem(code), cause);
    this.code = code;
  }

  public ErrorCode getCode() {
    return code;
  }

  private static ProblemDetail problem(ErrorCode code) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(code.status(), code.message());
    problem.setProperty("code", code.name());
    return problem;
  }
}
