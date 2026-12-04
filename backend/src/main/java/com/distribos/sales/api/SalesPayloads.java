package com.distribos.sales.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class SalesPayloads {

    private SalesPayloads() {
    }

    public record OrderResponse(
            UUID id,
            String orderNumber,
            String status,
            UUID customerId,
            UUID warehouseId,
            LocalDate requestedDeliveryDate,
            String currencyCode,
            String subtotalAmount,
            String discountAmount,
            String totalAmount,
            int version,
            List<LineResponse> lines,
            Instant createdAt,
            Instant submittedAt,
            Instant approvedAt,
            Instant cancelledAt) {
    }

    public record LineResponse(
            UUID id,
            UUID productId,
            UUID productUnitId,
            String unitCode,
            String quantity,
            String conversionFactor,
            String baseQuantity,
            String reservedBaseQuantity,
            String backorderedBaseQuantity,
            String deliveredBaseQuantity,
            String unitPrice,
            String discountAmount,
            String lineTotal) {
    }

    public record SaveOrderRequest(
            @NotNull UUID customerId,
            @NotNull UUID warehouseId,
            LocalDate requestedDeliveryDate,
            @NotNull @Size(min = 1) List<@Valid LineRequest> lines,
            Integer expectedVersion) {
    }

    public record LineRequest(
            @NotNull UUID productId,
            @NotNull UUID productUnitId,
            @NotNull @DecimalMin(value = "0.001", message = "La quantité est invalide.") BigDecimal quantity,
            @DecimalMin(value = "0.00", message = "Le prix est invalide.") BigDecimal unitPrice,
            @DecimalMin(value = "0.00", message = "La remise est invalide.") BigDecimal discountAmount) {
    }

    public record VersionRequest(Integer expectedVersion) {
    }
}
