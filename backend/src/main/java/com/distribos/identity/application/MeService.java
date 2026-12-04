package com.distribos.identity.application;

import com.distribos.identity.api.IdentityPayloads.ActiveCompanyRequest;
import com.distribos.identity.api.IdentityPayloads.CompanyMembershipView;
import com.distribos.identity.api.IdentityPayloads.CompanyView;
import com.distribos.identity.api.IdentityPayloads.MeResponse;
import com.distribos.identity.api.IdentityPayloads.PermissionsResponse;
import com.distribos.identity.application.CompanyProfileLookup.CompanySummary;
import com.distribos.identity.infrastructure.MembershipEntity;
import com.distribos.identity.infrastructure.MembershipRepository;
import com.distribos.identity.infrastructure.UserEntity;
import com.distribos.identity.infrastructure.UserRepository;
import com.distribos.shared.exception.ApiErrors;
import com.distribos.shared.security.Permission;
import com.distribos.shared.security.RolePermissions;
import com.distribos.shared.tenant.AccessContext;
import com.distribos.shared.tenant.CurrentAccess;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MeService {

  private final UserRepository users;
  private final MembershipRepository memberships;
  private final CompanyProfileLookup companies;

  public MeService(
      UserRepository users,
      MembershipRepository memberships,
      CompanyProfileLookup companies) {
    this.users = users;
    this.memberships = memberships;
    this.companies = companies;
  }

  @Transactional(readOnly = true)
  public MeResponse current() {
    return toResponse(AccessContext.require());
  }

  @Transactional(readOnly = true)
  public PermissionsResponse permissions() {
    CurrentAccess access = AccessContext.require();
    List<String> names = RolePermissions.of(access.role()).stream()
        .map(Permission::name)
        .sorted()
        .toList();
    return new PermissionsResponse(access.role().name(), names);
  }

  @Transactional
  public MeResponse activate(ActiveCompanyRequest request) {
    CurrentAccess access = AccessContext.require();
    MembershipEntity membership = memberships
        .findByUserIdAndCompanyIdAndActiveTrue(access.userId(), request.companyId())
        .orElseThrow(() ->
            ApiErrors.forbidden("Cette entreprise n'est pas accessible."));
    UserEntity user = users.findById(access.userId()).orElseThrow(ApiErrors::notFound);
    user.activateCompany(membership.getCompanyId());
    CurrentAccess switched = new CurrentAccess(
        access.userId(),
        membership.getCompanyId(),
        membership.getRole(),
        access.email(),
        access.displayName());
    return toResponse(switched);
  }

  private MeResponse toResponse(CurrentAccess access) {
    List<MembershipEntity> active = memberships
        .findByUserIdAndActiveTrueOrderByCreatedAtAsc(access.userId());
    Map<UUID, CompanySummary> profiles = companies.findAllByIds(active.stream()
            .map(MembershipEntity::getCompanyId)
            .toList())
        .stream()
        .collect(Collectors.toMap(CompanySummary::id, Function.identity()));
    List<CompanyMembershipView> views = active.stream()
        .map(membership -> {
          CompanySummary profile = profiles.get(membership.getCompanyId());
          String tradeName = profile == null ? "" : profile.tradeName();
          return new CompanyMembershipView(
              membership.getCompanyId(),
              tradeName,
              membership.getRole().name());
        })
        .sorted(Comparator.comparing(CompanyMembershipView::tradeName))
        .toList();
    CompanySummary activeCompany = companies.findById(access.companyId())
        .orElseThrow(ApiErrors::notFound);
    return new MeResponse(
        access.userId(),
        access.email(),
        access.displayName(),
        access.role().name(),
        new CompanyView(
            activeCompany.id(),
            activeCompany.tradeName(),
            activeCompany.currencyCode(),
            activeCompany.timeZone()),
        views);
  }
}
