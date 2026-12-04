package com.distribos.identity.api;

import com.distribos.identity.api.IdentityPayloads.InviteUserRequest;
import com.distribos.identity.api.IdentityPayloads.MembershipResponse;
import com.distribos.identity.api.IdentityPayloads.UpdateMembershipRequest;
import com.distribos.identity.application.UserAdminService;
import com.distribos.shared.api.PageResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

  private final UserAdminService users;

  public UserController(UserAdminService users) {
    this.users = users;
  }

  @GetMapping
  public PageResponse<MembershipResponse> list(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "") String q) {
    return users.list(page, size, q);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public MembershipResponse invite(@Valid @RequestBody InviteUserRequest request) {
    return users.invite(request);
  }

  @PatchMapping("/{membershipId}")
  public MembershipResponse update(
      @PathVariable UUID membershipId,
      @Valid @RequestBody UpdateMembershipRequest request) {
    return users.update(membershipId, request);
  }
}
