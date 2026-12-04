package com.distribos.shared.persistence;

import com.distribos.shared.exception.ApiErrors;
import com.distribos.shared.tenant.TenantContext;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.hibernate.Session;
import org.springframework.stereotype.Component;

@Component
public class CompanyFilter {

  public static final String NAME = "company";
  public static final String PARAMETER = "tenantCompanyId";
  public static final String CONDITION = "company_id = :tenantCompanyId";

  private final EntityManager entityManager;

  public CompanyFilter(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  public UUID enable() {
    UUID companyId = TenantContext.companyId()
        .orElseThrow(() -> ApiErrors.forbidden("Contexte entreprise absent."));
    entityManager.unwrap(Session.class)
        .enableFilter(NAME)
        .setParameter(PARAMETER, companyId);
    return companyId;
  }
}
