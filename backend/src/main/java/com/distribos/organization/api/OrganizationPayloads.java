package com.distribos.organization.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class OrganizationPayloads {

  private OrganizationPayloads() {
  }

  public record CompanyResponse(
      UUID id,
      String tradeName,
      String legalName,
      String address,
      String phone,
      String email,
      String countryCode,
      String currencyCode,
      String timeZone,
      Instant createdAt,
      Instant updatedAt) {
  }

  public record UpdateCompanyRequest(
      @NotBlank @Size(max = 160) String tradeName,
      @NotBlank @Size(max = 160) String legalName,
      @Size(max = 240) String address,
      @Size(max = 40) String phone,
      @Email @Size(max = 160) String email,
      @NotBlank @Pattern(regexp = "[A-Za-z]{2}", message = "Code pays invalide.")
      String countryCode,
      @NotBlank @Pattern(regexp = "[A-Za-z]{3}", message = "Code devise invalide.")
      String currencyCode,
      @NotBlank @Size(max = 64) String timeZone) {
  }

  public record WarehouseResponse(
      UUID id,
      String code,
      String name,
      String address,
      String managerName,
      boolean isActive,
      Instant createdAt) {
  }

  public record SaveWarehouseRequest(
      @NotBlank @Size(max = 40) String code,
      @NotBlank @Size(max = 160) String name,
      @Size(max = 240) String address,
      @Size(max = 160) String managerName,
      Boolean isActive) {
  }
}
