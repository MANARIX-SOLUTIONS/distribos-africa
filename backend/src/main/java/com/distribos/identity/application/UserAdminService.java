package com.distribos.identity.application;

import static com.distribos.identity.api.IdentityPayloads.DriverResponse;
import static com.distribos.identity.api.IdentityPayloads.InviteUserRequest;
import static com.distribos.identity.api.IdentityPayloads.MembershipResponse;
import static com.distribos.identity.api.IdentityPayloads.UpdateMembershipRequest;

import com.distribos.identity.infrastructure.MembershipEntity;
import com.distribos.identity.infrastructure.MembershipRepository;
import com.distribos.identity.infrastructure.UserEntity;
import com.distribos.identity.infrastructure.UserRepository;
import com.distribos.shared.api.PageResponse;
import com.distribos.shared.api.Pages;
import com.distribos.shared.exception.ApiErrors;
import com.distribos.shared.security.AccessGuard;
import com.distribos.shared.security.Permission;
import com.distribos.shared.security.Role;
import com.distribos.shared.text.TextValues;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserAdminService {

  private final AccessGuard accessGuard;
  private final MembershipRepository memberships;
  private final UserRepository users;

  public UserAdminService(
      AccessGuard accessGuard,
      MembershipRepository memberships,
      UserRepository users) {
    this.accessGuard = accessGuard;
    this.memberships = memberships;
    this.users = users;
  }

  @Transactional(readOnly = true)
  public PageResponse<MembershipResponse> list(int page, int size, String query) {
    UUID companyId = accessGuard.companyId(Permission.USERS_READ);
    Page<MembershipEntity> result = memberships.search(
        companyId,
        Pages.term(query),
        Pages.request(page, size));
    Map<UUID, UserEntity> known = users.findAllById(result.stream()
            .map(MembershipEntity::getUserId)
            .filter(id -> id != null)
            .toList())
        .stream()
        .collect(Collectors.toMap(UserEntity::getId, Function.identity()));
    return Pages.of(result.map(membership -> toResponse(membership, known)));
  }

  @Transactional(readOnly = true)
  public List<DriverResponse> listDrivers() {
    UUID companyId = accessGuard.companyId(Permission.DELIVERIES_READ);
    Page<MembershipEntity> result = memberships.search(
        companyId,
        "",
        Pages.request(0, 100));
    Map<UUID, UserEntity> known = users.findAllById(result.stream()
            .map(MembershipEntity::getUserId)
            .filter(id -> id != null)
            .toList())
        .stream()
        .collect(Collectors.toMap(UserEntity::getId, Function.identity()));
    List<DriverResponse> drivers = new ArrayList<>();
    for (MembershipEntity membership : result) {
      if (membership.getRole() != Role.DRIVER
          || !membership.isActive()
          || membership.getUserId() == null) {
        continue;
      }
      UserEntity user = known.get(membership.getUserId());
      drivers.add(new DriverResponse(
          membership.getUserId(),
          membership.getEmail(),
          user == null ? null : user.getDisplayName()));
    }
    return List.copyOf(drivers);
  }

  @Transactional
  public MembershipResponse invite(InviteUserRequest request) {
    UUID companyId = accessGuard.companyId(Permission.USERS_WRITE);
    String email = TextValues.email(request.email());
    if (email == null) {
      throw ApiErrors.validation("L'adresse e-mail est obligatoire.");
    }
    if (memberships.existsByCompanyIdAndEmail(companyId, email)) {
      throw ApiErrors.conflict("Cet e-mail est déjà membre de l'entreprise.");
    }
    UserEntity existing = users.findByEmail(email).orElse(null);
    MembershipEntity membership = memberships.save(
        MembershipEntity.invite(companyId, email, request.role(), existing));
    return toResponse(membership, existing);
  }

  @Transactional
  public MembershipResponse update(UUID membershipId, UpdateMembershipRequest request) {
    UUID companyId = accessGuard.companyId(Permission.USERS_WRITE);
    MembershipEntity membership = memberships.findByIdAndCompanyId(membershipId, companyId)
        .orElseThrow(ApiErrors::notFound);
    boolean removesAdmin = membership.getRole() == Role.ADMIN
        && membership.isActive()
        && (request.role() != Role.ADMIN || !request.isActive());
    if (removesAdmin) {
      long admins = memberships.countByCompanyIdAndRoleAndActiveTrue(companyId, Role.ADMIN);
      if (admins <= 1) {
        throw ApiErrors.conflict(
            "L'entreprise doit conserver un administrateur actif.");
      }
    }
    membership.change(request.role(), request.isActive());
    UserEntity user = membership.getUserId() == null
        ? null
        : users.findById(membership.getUserId()).orElse(null);
    return toResponse(membership, user);
  }

  private static MembershipResponse toResponse(
      MembershipEntity membership,
      Map<UUID, UserEntity> known) {
    UserEntity user = membership.getUserId() == null
        ? null
        : known.get(membership.getUserId());
    return toResponse(membership, user);
  }

  private static MembershipResponse toResponse(
      MembershipEntity membership,
      UserEntity user) {
    return new MembershipResponse(
        membership.getId(),
        membership.getUserId(),
        membership.getEmail(),
        user == null ? null : user.getDisplayName(),
        membership.getRole().name(),
        membership.isActive(),
        membership.getUserId() == null);
  }
}
