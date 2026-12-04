package com.distribos.identity.application;

import com.distribos.shared.security.Role;
import java.util.UUID;

public interface CompanyMemberLookup {

  boolean isActiveMember(UUID companyId, UUID userId, Role role);
}
