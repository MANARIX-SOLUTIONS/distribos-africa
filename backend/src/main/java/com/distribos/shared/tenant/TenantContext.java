package com.distribos.shared.tenant;

import java.util.Optional;
import java.util.UUID;

/**
 * Server-side tenant holder. Identity resolution arrives with EPIC-02.
 * Callers must not trust a company id sent by the client.
 */
public final class TenantContext {

  private static final ThreadLocal<UUID> COMPANY_ID = new ThreadLocal<>();

  private TenantContext() {
  }

  public static void setCompanyId(UUID companyId) {
    COMPANY_ID.set(companyId);
  }

  public static Optional<UUID> companyId() {
    return Optional.ofNullable(COMPANY_ID.get());
  }

  public static void clear() {
    COMPANY_ID.remove();
  }
}
