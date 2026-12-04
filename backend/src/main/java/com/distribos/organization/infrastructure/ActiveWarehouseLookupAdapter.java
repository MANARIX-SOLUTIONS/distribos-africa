package com.distribos.organization.infrastructure;

import com.distribos.organization.application.ActiveWarehouseLookup;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ActiveWarehouseLookupAdapter implements ActiveWarehouseLookup {

  private final WarehouseRepository warehouses;

  public ActiveWarehouseLookupAdapter(WarehouseRepository warehouses) {
    this.warehouses = warehouses;
  }

  @Override
  public boolean isActive(UUID companyId, UUID warehouseId) {
    return warehouses.findByIdAndCompanyId(warehouseId, companyId)
        .map(warehouse -> warehouse.isActive())
        .orElse(false);
  }
}
