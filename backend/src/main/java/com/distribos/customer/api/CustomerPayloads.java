package com.distribos.customer.api;

import com.distribos.customer.domain.CustomerType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class CustomerPayloads {

  private CustomerPayloads() {
  }

  public record CustomerResponse(
      UUID id,
      String customerCode,
      String name,
      String phone,
      String email,
      String address,
      String customerType,
      String creditLimit,
      int paymentTermDays,
      boolean isActive,
      Instant createdAt) {
  }

  public record SaveCustomerRequest(
      @NotBlank @Size(max = 40) String customerCode,
      @NotBlank @Size(max = 160) String name,
      @Size(max = 40) String phone,
      @Email @Size(max = 160) String email,
      @Size(max = 240) String address,
      @NotNull CustomerType customerType,
      @NotNull @DecimalMin(value = "0.00", message = "Le plafond de crédit est invalide.")
      BigDecimal creditLimit,
      @NotNull @Min(0) @Max(3650) Integer paymentTermDays,
      Boolean isActive) {
  }
}
