package com.distribos.organization.application;

import java.util.UUID;

public interface ActiveWarehouseLookup {

  boolean isActive(UUID companyId, UUID warehouseId);
}
