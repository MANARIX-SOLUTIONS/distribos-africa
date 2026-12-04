package com.distribos.identity.infrastructure;

import com.distribos.identity.application.CompanyMemberLookup;
import com.distribos.shared.security.Role;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class CompanyMemberLookupAdapter implements CompanyMemberLookup {

  private final MembershipRepository memberships;

  public CompanyMemberLookupAdapter(MembershipRepository memberships) {
    this.memberships = memberships;
  }

  @Override
  public boolean isActiveMember(UUID companyId, UUID userId, Role role) {
    return memberships.findByUserIdAndCompanyIdAndActiveTrue(userId, companyId)
        .filter(membership -> membership.getRole() == role)
        .isPresent();
  }
}
