package com.distribos.catalog.infrastructure;

import com.distribos.catalog.application.SaleUnitLookup;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class SaleUnitLookupAdapter implements SaleUnitLookup {

  private final ProductUnitRepository units;
  private final ProductRepository products;

  public SaleUnitLookupAdapter(ProductUnitRepository units, ProductRepository products) {
    this.units = units;
    this.products = products;
  }

  @Override
  public Optional<SaleUnit> findUnit(UUID companyId, UUID productId, UUID unitId) {
    return units.findByIdAndCompanyId(unitId, companyId)
        .filter(unit -> unit.getProduct().getId().equals(productId))
        .map(unit -> new SaleUnit(
            productId,
            unit.getId(),
            unit.getCode(),
            unit.getConversionFactor(),
            unit.getSalePrice() == null
                ? unit.getProduct().getSalePrice()
                : unit.getSalePrice(),
            unit.getProduct().isActive(),
            unit.isActive()));
  }

  @Override
  public boolean productExists(UUID companyId, UUID productId) {
    return products.findByIdAndCompanyId(productId, companyId).isPresent();
  }
}
