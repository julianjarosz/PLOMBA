package pl.warszawa.plomba.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class RoleChangeRequestTests {

  @Autowired MockMvc mvc;
  @Autowired UserRepository users;

  @Test
  void citizenSeesOnlyOwnRequests() throws Exception {
    AppUser citizen = createUser(Role.CITIZEN);
    AppUser other = createUser(Role.CITIZEN);
    String mine = submitAndGetId(citizen, "MANAGER");
    String theirs = submitAndGetId(other, "MANAGER");

    mvc.perform(get("/api/role-requests/me").with(as(citizen)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].id").value(mine))
        .andExpect(jsonPath("$[*].id", not(hasItem(theirs))));
  }

  @Test
  void citizenCanSubmitRequestAndSeeIt() throws Exception {
    AppUser citizen = createUser(Role.CITIZEN);

    String id =
        JsonPath.read(
            submit(citizen, "MANAGER")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.requestedRole").value("MANAGER"))
                .andExpect(jsonPath("$.currentRole").value("CITIZEN"))
                .andReturn()
                .getResponse()
                .getContentAsString(),
            "$.id");

    mvc.perform(get("/api/role-requests/me").with(as(citizen)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(id));
  }

  @Test
  void requestWithoutTokenReturns401() throws Exception {
    mvc.perform(
            post("/api/role-requests")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"requestedRole\":\"MANAGER\"}"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void secondPendingRequestIsRejected() throws Exception {
    AppUser citizen = createUser(Role.CITIZEN);
    submit(citizen, "MANAGER").andExpect(status().isCreated());

    submit(citizen, "ADMIN")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ROLE_REQUEST_ALREADY_PENDING"));
  }

  @Test
  void requestingCurrentRoleIsRejected() throws Exception {
    AppUser citizen = createUser(Role.CITIZEN);

    submit(citizen, "CITIZEN")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ROLE_ALREADY_ASSIGNED"));
  }

  @Test
  void missingRequestedRoleIsRejected() throws Exception {
    AppUser citizen = createUser(Role.CITIZEN);

    mvc.perform(
            post("/api/role-requests")
                .with(as(citizen))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"no role\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("ROLE_REQUEST_INVALID"));
  }

  @Test
  void tooLongReasonIsRejected() throws Exception {
    AppUser citizen = createUser(Role.CITIZEN);
    String reason = "a".repeat(1001);

    mvc.perform(
            post("/api/role-requests")
                .with(as(citizen))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"requestedRole\":\"MANAGER\",\"reason\":\"" + reason + "\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("ROLE_REQUEST_INVALID"));
  }

  @Test
  void citizenCannotUseAdminEndpoints() throws Exception {
    AppUser citizen = createUser(Role.CITIZEN);
    AppUser other = createUser(Role.CITIZEN);
    String id = submitAndGetId(other, "MANAGER");

    mvc.perform(get("/api/admin/role-requests").with(as(citizen)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    decide(citizen, id, "approve")
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

    assertThat(roleOf(other)).isEqualTo(Role.CITIZEN);
  }

  @Test
  void managerCannotUseAdminEndpoints() throws Exception {
    AppUser manager = createUser(Role.MANAGER);

    mvc.perform(get("/api/admin/role-requests").with(as(manager)))
        .andExpect(status().isForbidden());
  }

  @Test
  void adminSeesPendingRequests() throws Exception {
    AppUser citizen = createUser(Role.CITIZEN);
    AppUser admin = createUser(Role.ADMIN);
    String id = submitAndGetId(citizen, "MANAGER");

    mvc.perform(get("/api/admin/role-requests").with(as(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].id", hasItem(id)));
  }

  @Test
  void adminApprovesRequestAndRoleChanges() throws Exception {
    AppUser citizen = createUser(Role.CITIZEN);
    AppUser admin = createUser(Role.ADMIN);
    String id = submitAndGetId(citizen, "MANAGER");

    decide(admin, id, "approve")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("APPROVED"))
        .andExpect(jsonPath("$.currentRole").value("MANAGER"))
        .andExpect(jsonPath("$.decidedBy").value(admin.getId().toString()))
        .andExpect(jsonPath("$.decidedAt").isNotEmpty());

    assertThat(roleOf(citizen)).isEqualTo(Role.MANAGER);
  }

  @Test
  void adminRejectsRequestAndRoleStaysTheSame() throws Exception {
    AppUser citizen = createUser(Role.CITIZEN);
    AppUser admin = createUser(Role.ADMIN);
    String id = submitAndGetId(citizen, "MANAGER");

    decide(admin, id, "reject")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("REJECTED"));

    assertThat(roleOf(citizen)).isEqualTo(Role.CITIZEN);
  }

  @Test
  void userCanSubmitAgainAfterRejection() throws Exception {
    AppUser citizen = createUser(Role.CITIZEN);
    AppUser admin = createUser(Role.ADMIN);
    decide(admin, submitAndGetId(citizen, "MANAGER"), "reject").andExpect(status().isOk());

    submit(citizen, "MANAGER").andExpect(status().isCreated());
  }

  @Test
  void decidedRequestCannotBeDecidedAgain() throws Exception {
    AppUser citizen = createUser(Role.CITIZEN);
    AppUser admin = createUser(Role.ADMIN);
    String id = submitAndGetId(citizen, "MANAGER");
    decide(admin, id, "reject").andExpect(status().isOk());

    decide(admin, id, "approve")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ROLE_REQUEST_ALREADY_DECIDED"));

    assertThat(roleOf(citizen)).isEqualTo(Role.CITIZEN);
  }

  @Test
  void adminCannotDecideOwnRequest() throws Exception {
    AppUser admin = createUser(Role.ADMIN);
    String id = submitAndGetId(admin, "MANAGER");

    decide(admin, id, "approve")
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("CANNOT_DECIDE_OWN_REQUEST"));
  }

  @Test
  void unknownRequestReturns404() throws Exception {
    AppUser admin = createUser(Role.ADMIN);

    decide(admin, UUID.randomUUID().toString(), "approve")
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("ROLE_REQUEST_NOT_FOUND"));
  }

  private AppUser createUser(Role role) {
    AppUser user =
        new AppUser("google-" + UUID.randomUUID(), UUID.randomUUID() + "@example.org", "Test");
    user.setRole(role);
    return users.save(user);
  }

  private Role roleOf(AppUser user) {
    return users.findById(user.getId()).orElseThrow().getRole();
  }

  private JwtRequestPostProcessor as(AppUser user) {
    return jwt()
        .jwt(j -> j.subject(user.getId().toString()))
        .authorities(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
  }

  private ResultActions submit(AppUser user, String role) throws Exception {
    return mvc.perform(
        post("/api/role-requests")
            .with(as(user))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"requestedRole\":\"" + role + "\",\"reason\":\"test\"}"));
  }

  private String submitAndGetId(AppUser user, String role) throws Exception {
    String body =
        submit(user, role)
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(body, "$.id");
  }

  private ResultActions decide(AppUser admin, String requestId, String action) throws Exception {
    return mvc.perform(
        post("/api/admin/role-requests/{id}/{action}", requestId, action).with(as(admin)));
  }
}
