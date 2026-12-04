package com.distribos.catalog.application;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface SaleUnitLookup {

  Optional<SaleUnit> findUnit(UUID companyId, UUID productId, UUID unitId);

  boolean productExists(UUID companyId, UUID productId);

  record SaleUnit(
      UUID productId,
      UUID unitId,
      String code,
      BigDecimal factor,
      BigDecimal price,
      boolean productActive,
      boolean unitActive) {
  }
}
