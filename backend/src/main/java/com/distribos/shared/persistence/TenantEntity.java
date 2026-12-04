package com.distribos.shared.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.util.UUID;

@MappedSuperclass
public abstract class TenantEntity extends TimestampedEntity {

  @Column(name = "company_id", nullable = false, updatable = false)
  private UUID companyId;

  protected TenantEntity() {
  }

  protected void assignTenant(UUID companyId) {
    this.companyId = companyId;
  }

  public UUID getCompanyId() {
    return companyId;
  }
}
