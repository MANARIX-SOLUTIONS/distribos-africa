package com.distribos.customer.infrastructure;

import com.distribos.customer.domain.CustomerType;
import com.distribos.shared.persistence.CompanyFilter;
import com.distribos.shared.persistence.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "customers")
@Filter(name = CompanyFilter.NAME, condition = CompanyFilter.CONDITION)
public class CustomerEntity extends TenantEntity {

  @Id
  private UUID id;

  @Column(name = "customer_code", nullable = false, length = 40)
  private String customerCode;

  @Column(nullable = false, length = 160)
  private String name;

  @Column(length = 40)
  private String phone;

  @Column(length = 160)
  private String email;

  @Column(length = 240)
  private String address;

  @Enumerated(EnumType.STRING)
  @Column(name = "customer_type", nullable = false, length = 32)
  private CustomerType customerType;

  @Column(name = "credit_limit", nullable = false, precision = 19, scale = 4)
  private BigDecimal creditLimit;

  @Column(name = "payment_term_days", nullable = false)
  private int paymentTermDays;

  @Column(name = "is_active", nullable = false)
  private boolean active;

  protected CustomerEntity() {
  }

  public static CustomerEntity create(
      UUID companyId,
      String customerCode,
      String name,
      String phone,
      String email,
      String address,
      CustomerType customerType,
      BigDecimal creditLimit,
      int paymentTermDays) {
    CustomerEntity customer = new CustomerEntity();
    customer.id = UUID.randomUUID();
    customer.assignTenant(companyId);
    customer.customerCode = customerCode;
    customer.name = name;
    customer.phone = phone;
    customer.email = email;
    customer.address = address;
    customer.customerType = customerType;
    customer.creditLimit = creditLimit;
    customer.paymentTermDays = paymentTermDays;
    customer.active = true;
    return customer;
  }

  public void update(
      String customerCode,
      String name,
      String phone,
      String email,
      String address,
      CustomerType customerType,
      BigDecimal creditLimit,
      int paymentTermDays,
      boolean active) {
    this.customerCode = customerCode;
    this.name = name;
    this.phone = phone;
    this.email = email;
    this.address = address;
    this.customerType = customerType;
    this.creditLimit = creditLimit;
    this.paymentTermDays = paymentTermDays;
    this.active = active;
  }

  public UUID getId() {
    return id;
  }

  public String getCustomerCode() {
    return customerCode;
  }

  public String getName() {
    return name;
  }

  public String getPhone() {
    return phone;
  }

  public String getEmail() {
    return email;
  }

  public String getAddress() {
    return address;
  }

  public CustomerType getCustomerType() {
    return customerType;
  }

  public BigDecimal getCreditLimit() {
    return creditLimit;
  }

  public int getPaymentTermDays() {
    return paymentTermDays;
  }

  public boolean isActive() {
    return active;
  }
}
