package com.distribos.organization.infrastructure;

import com.distribos.identity.application.CompanyProfileLookup;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class CompanyProfileLookupAdapter implements CompanyProfileLookup {

  private final CompanyRepository companies;

  public CompanyProfileLookupAdapter(CompanyRepository companies) {
    this.companies = companies;
  }

  @Override
  public Optional<CompanySummary> findById(UUID id) {
    return companies.findById(id).map(CompanyProfileLookupAdapter::toSummary);
  }

  @Override
  public List<CompanySummary> findAllByIds(Collection<UUID> ids) {
    return companies.findAllByIdIn(ids).stream()
        .map(CompanyProfileLookupAdapter::toSummary)
        .toList();
  }

  private static CompanySummary toSummary(CompanyEntity company) {
    return new CompanySummary(
        company.getId(),
        company.getTradeName(),
        company.getCurrencyCode(),
        company.getTimeZone());
  }
}
