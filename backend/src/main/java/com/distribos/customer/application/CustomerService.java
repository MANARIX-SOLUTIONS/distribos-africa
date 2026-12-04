package com.distribos.customer.application;

import com.distribos.customer.api.CustomerPayloads.CustomerResponse;
import com.distribos.customer.api.CustomerPayloads.SaveCustomerRequest;
import com.distribos.customer.infrastructure.CustomerEntity;
import com.distribos.customer.infrastructure.CustomerRepository;
import com.distribos.shared.api.PageResponse;
import com.distribos.shared.api.Pages;
import com.distribos.shared.exception.ApiErrors;
import com.distribos.shared.persistence.DecimalValues;
import com.distribos.shared.security.AccessGuard;
import com.distribos.shared.security.Permission;
import com.distribos.shared.text.TextValues;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

  private final AccessGuard accessGuard;
  private final CustomerRepository customers;

  public CustomerService(AccessGuard accessGuard, CustomerRepository customers) {
    this.accessGuard = accessGuard;
    this.customers = customers;
  }

  @Transactional(readOnly = true)
  public PageResponse<CustomerResponse> list(int page, int size, String query) {
    UUID companyId = accessGuard.companyId(Permission.CUSTOMERS_READ);
    Page<CustomerEntity> result = customers.search(
        companyId,
        Pages.term(query),
        Pages.request(page, size));
    return Pages.of(result.map(CustomerService::toResponse));
  }

  @Transactional(readOnly = true)
  public CustomerResponse get(UUID customerId) {
    UUID companyId = accessGuard.companyId(Permission.CUSTOMERS_READ);
    return toResponse(load(customerId, companyId));
  }

  @Transactional
  public CustomerResponse create(SaveCustomerRequest request) {
    UUID companyId = accessGuard.companyId(Permission.CUSTOMERS_WRITE);
    String code = TextValues.code(request.customerCode());
    if (customers.existsByCompanyIdAndCustomerCode(companyId, code)) {
      throw ApiErrors.conflict("Ce code client existe déjà.");
    }
    CustomerEntity customer = customers.save(CustomerEntity.create(
        companyId,
        code,
        request.name().trim(),
        TextValues.optional(request.phone()),
        TextValues.email(request.email()),
        TextValues.optional(request.address()),
        request.customerType(),
        DecimalValues.money(request.creditLimit()),
        request.paymentTermDays()));
    return toResponse(customer);
  }

  @Transactional
  public CustomerResponse update(UUID customerId, SaveCustomerRequest request) {
    UUID companyId = accessGuard.companyId(Permission.CUSTOMERS_WRITE);
    CustomerEntity customer = load(customerId, companyId);
    String code = TextValues.code(request.customerCode());
    if (!customer.getCustomerCode().equals(code)
        && customers.existsByCompanyIdAndCustomerCode(companyId, code)) {
      throw ApiErrors.conflict("Ce code client existe déjà.");
    }
    boolean active = request.isActive() == null || request.isActive();
    customer.update(
        code,
        request.name().trim(),
        TextValues.optional(request.phone()),
        TextValues.email(request.email()),
        TextValues.optional(request.address()),
        request.customerType(),
        DecimalValues.money(request.creditLimit()),
        request.paymentTermDays(),
        active);
    return toResponse(customer);
  }

  private CustomerEntity load(UUID customerId, UUID companyId) {
    return customers.findByIdAndCompanyId(customerId, companyId)
        .orElseThrow(ApiErrors::notFound);
  }

  private static CustomerResponse toResponse(CustomerEntity customer) {
    return new CustomerResponse(
        customer.getId(),
        customer.getCustomerCode(),
        customer.getName(),
        customer.getPhone(),
        customer.getEmail(),
        customer.getAddress(),
        customer.getCustomerType().name(),
        DecimalValues.moneyText(customer.getCreditLimit()),
        customer.getPaymentTermDays(),
        customer.isActive(),
        customer.getCreatedAt());
  }
}
