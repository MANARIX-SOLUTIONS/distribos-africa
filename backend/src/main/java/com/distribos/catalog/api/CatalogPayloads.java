package com.distribos.catalog.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CatalogPayloads {

  private CatalogPayloads() {
  }

  public record ProductResponse(
      UUID id,
      String sku,
      String name,
      String description,
      String category,
      String baseUnit,
      String salePrice,
      String currencyCode,
      String stockAlertThreshold,
      boolean isActive,
      List<UnitResponse> units,
      Instant createdAt) {
  }

  public record UnitResponse(
      UUID id,
      String code,
      String name,
      String conversionFactor,
      @JsonProperty("isBase") boolean base,
      String salePrice,
      boolean isActive) {
  }

  public record SaveProductRequest(
      @NotBlank @Size(max = 40) String sku,
      @NotBlank @Size(max = 160) String name,
      @Size(max = 500) String description,
      @Size(max = 80) String category,
      @Size(max = 40) String baseUnit,
      @NotNull @DecimalMin(value = "0.00", message = "Le prix est invalide.")
      BigDecimal salePrice,
      @NotNull @DecimalMin(value = "0.000", message = "Le seuil d'alerte est invalide.")
      BigDecimal stockAlertThreshold,
      Boolean isActive,
      @Valid List<UnitRequest> units) {
  }

  public record UnitRequest(
      @NotBlank @Size(max = 40) String code,
      @NotBlank @Size(max = 80) String name,
      @NotNull @DecimalMin(value = "0.001", message = "Le facteur de conversion est invalide.")
      BigDecimal conversionFactor,
      @JsonProperty("isBase") boolean base,
      @DecimalMin(value = "0.00", message = "Le prix de l'unité est invalide.")
      BigDecimal salePrice) {
  }
}
