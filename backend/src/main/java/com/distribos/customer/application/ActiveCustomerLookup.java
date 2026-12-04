package com.distribos.customer.application;

import java.util.UUID;

public interface ActiveCustomerLookup {

  boolean isActive(UUID companyId, UUID customerId);
}
