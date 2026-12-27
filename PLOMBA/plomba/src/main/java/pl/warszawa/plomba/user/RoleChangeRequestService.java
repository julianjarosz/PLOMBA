package pl.warszawa.plomba.user;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warszawa.plomba.error.ApiException;
import pl.warszawa.plomba.error.ErrorCode;

@Service
public class RoleChangeRequestService {

  static final int MAX_REASON_LENGTH = 1000;

  private final RoleChangeRequestRepository requests;
  private final UserRepository users;

  public RoleChangeRequestService(RoleChangeRequestRepository requests, UserRepository users) {
    this.requests = requests;
    this.users = users;
  }

  @Transactional
  public RoleChangeRequestResponse create(UUID userId, Role requestedRole, String reason) {
    if (requestedRole == null || (reason != null && reason.length() > MAX_REASON_LENGTH)) {
      throw new ApiException(ErrorCode.ROLE_REQUEST_INVALID);
    }
    AppUser user = findUser(userId);
    if (user.getRole() == requestedRole) {
      throw new ApiException(ErrorCode.ROLE_ALREADY_ASSIGNED);
    }
    if (requests.existsByUserIdAndStatus(userId, RoleChangeRequestStatus.PENDING)) {
      throw new ApiException(ErrorCode.ROLE_REQUEST_ALREADY_PENDING);
    }
    RoleChangeRequest saved = requests.save(new RoleChangeRequest(user, requestedRole, reason));
    return RoleChangeRequestResponse.from(saved);
  }

  @Transactional(readOnly = true)
  public List<RoleChangeRequestResponse> listMine(UUID userId) {
    return requests.findByUserIdOrderByCreatedAtDesc(userId).stream()
        .map(RoleChangeRequestResponse::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<RoleChangeRequestResponse> listByStatus(RoleChangeRequestStatus status) {
    return requests.findByStatusOrderByCreatedAtAsc(status).stream()
        .map(RoleChangeRequestResponse::from)
        .toList();
  }

  @Transactional
  public RoleChangeRequestResponse approve(UUID requestId, UUID adminId) {
    RoleChangeRequest request = findPendingForDecision(requestId, adminId);
    request.approve(findUser(adminId));
    return RoleChangeRequestResponse.from(request);
  }

  @Transactional
  public RoleChangeRequestResponse reject(UUID requestId, UUID adminId) {
    RoleChangeRequest request = findPendingForDecision(requestId, adminId);
    request.reject(findUser(adminId));
    return RoleChangeRequestResponse.from(request);
  }

  private RoleChangeRequest findPendingForDecision(UUID requestId, UUID adminId) {
    RoleChangeRequest request =
        requests
            .findById(requestId)
            .orElseThrow(() -> new ApiException(ErrorCode.ROLE_REQUEST_NOT_FOUND));
    if (request.getUser().getId().equals(adminId)) {
      throw new ApiException(ErrorCode.CANNOT_DECIDE_OWN_REQUEST);
    }
    if (request.getStatus() != RoleChangeRequestStatus.PENDING) {
      throw new ApiException(ErrorCode.ROLE_REQUEST_ALREADY_DECIDED);
    }
    return request;
  }

  private AppUser findUser(UUID id) {
    return users.findById(id).orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
  }
}
