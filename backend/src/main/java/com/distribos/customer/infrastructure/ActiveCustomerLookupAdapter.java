package com.distribos.customer.infrastructure;

import com.distribos.customer.application.ActiveCustomerLookup;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ActiveCustomerLookupAdapter implements ActiveCustomerLookup {

  private final CustomerRepository customers;

  public ActiveCustomerLookupAdapter(CustomerRepository customers) {
    this.customers = customers;
  }

  @Override
  public boolean isActive(UUID companyId, UUID customerId) {
    return customers.findByIdAndCompanyId(customerId, companyId)
        .map(customer -> customer.isActive())
        .orElse(false);
  }
}
