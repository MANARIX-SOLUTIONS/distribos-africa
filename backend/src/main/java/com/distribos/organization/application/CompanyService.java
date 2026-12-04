package com.distribos.organization.application;

import com.distribos.organization.api.OrganizationPayloads.CompanyResponse;
import com.distribos.organization.api.OrganizationPayloads.UpdateCompanyRequest;
import com.distribos.organization.infrastructure.CompanyEntity;
import com.distribos.organization.infrastructure.CompanyRepository;
import com.distribos.shared.exception.ApiErrors;
import com.distribos.shared.security.AccessGuard;
import com.distribos.shared.security.Permission;
import com.distribos.shared.text.TextValues;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanyService {

  private final AccessGuard accessGuard;
  private final CompanyRepository companies;

  public CompanyService(AccessGuard accessGuard, CompanyRepository companies) {
    this.accessGuard = accessGuard;
    this.companies = companies;
  }

  @Transactional(readOnly = true)
  public CompanyResponse current() {
    UUID companyId = accessGuard.companyId(Permission.COMPANY_READ);
    return toResponse(load(companyId));
  }

  @Transactional
  public CompanyResponse update(UpdateCompanyRequest request) {
    UUID companyId = accessGuard.companyId(Permission.COMPANY_WRITE);
    CompanyEntity company = load(companyId);
    company.update(
        request.tradeName().trim(),
        request.legalName().trim(),
        TextValues.optional(request.address()),
        TextValues.optional(request.phone()),
        TextValues.email(request.email()),
        request.countryCode().trim().toUpperCase(Locale.ROOT),
        request.currencyCode().trim().toUpperCase(Locale.ROOT),
        request.timeZone().trim());
    return toResponse(company);
  }

  private CompanyEntity load(UUID companyId) {
    return companies.findById(companyId).orElseThrow(ApiErrors::notFound);
  }

  static CompanyResponse toResponse(CompanyEntity company) {
    return new CompanyResponse(
        company.getId(),
        company.getTradeName(),
        company.getLegalName(),
        company.getAddress(),
        company.getPhone(),
        company.getEmail(),
        company.getCountryCode(),
        company.getCurrencyCode(),
        company.getTimeZone(),
        company.getCreatedAt(),
        company.getUpdatedAt());
  }
}
