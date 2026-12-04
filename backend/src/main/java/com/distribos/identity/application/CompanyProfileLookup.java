package com.distribos.identity.application;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CompanyProfileLookup {

  Optional<CompanySummary> findById(UUID id);

  List<CompanySummary> findAllByIds(Collection<UUID> ids);

  record CompanySummary(
      UUID id,
      String tradeName,
      String currencyCode,
      String timeZone) {
  }
}
