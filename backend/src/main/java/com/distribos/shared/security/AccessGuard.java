package com.distribos.shared.security;

import com.distribos.shared.exception.ApiErrors;
import com.distribos.shared.persistence.CompanyFilter;
import com.distribos.shared.tenant.AccessContext;
import com.distribos.shared.tenant.CurrentAccess;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class AccessGuard {

  private final CompanyFilter companyFilter;

  public AccessGuard(CompanyFilter companyFilter) {
    this.companyFilter = companyFilter;
  }

  public CurrentAccess require(Permission permission) {
    CurrentAccess access = AccessContext.require();
    if (!RolePermissions.allows(access.role(), permission)) {
      throw ApiErrors.forbidden("Permission insuffisante.");
    }
    companyFilter.enable();
    return access;
  }

  public UUID companyId(Permission permission) {
    return require(permission).companyId();
  }
}
