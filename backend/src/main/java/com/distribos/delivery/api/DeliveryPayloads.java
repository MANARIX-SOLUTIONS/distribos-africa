package com.distribos.delivery.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class DeliveryPayloads {

    private DeliveryPayloads() {
    }

    public record DeliveryResponse(
            UUID id,
            String deliveryNumber,
            String status,
            UUID orderId,
            UUID warehouseId,
            UUID assignedDriverUserId,
            Instant deliveredAt,
            String receivedByName,
            String podObjectKey,
            Instant validatedAt,
            Instant cancelledAt,
            int version,
            boolean invoiceEligible,
            List<DeliveryLineResponse> lines,
            Instant createdAt) {
    }

    public record DeliveryLineResponse(
            UUID id,
            UUID orderLineId,
            UUID productId,
            UUID productUnitId,
            String unitCode,
            String plannedQuantity,
            String deliveredQuantity,
            String conversionFactor,
            String plannedBaseQuantity,
            String deliveredBaseQuantity) {
    }

    public record CreateDeliveryRequest(
            @NotNull UUID orderId,
            UUID warehouseId,
            @NotNull @Size(min = 1) List<@Valid PlannedLineRequest> lines) {
    }

    public record UpdateDeliveryRequest(
            UUID assignedDriverUserId,
            List<@Valid PlannedLineRequest> lines,
            Integer expectedVersion) {
    }

    public record PlannedLineRequest(
            @NotNull UUID orderLineId,
            @NotNull @DecimalMin(value = "0.001", message = "La quantité est invalide.") BigDecimal plannedQuantity) {
    }

    public record ValidateDeliveryRequest(
            @NotNull Instant deliveredAt,
            @Size(max = 160) String receivedByName,
            ProofOfDelivery proofOfDelivery,
            @NotNull @Size(min = 1) List<@Valid ValidateLineRequest> lines,
            Integer expectedVersion) {
    }

    public record ProofOfDelivery(@Size(max = 512) String objectKey) {
    }

    public record ValidateLineRequest(
            @NotNull UUID deliveryLineId,
            @NotNull @DecimalMin(value = "0.001", message = "La quantité est invalide.") BigDecimal deliveredQuantity) {
    }

    public record DeliveryValidationResult(
            UUID id,
            String status,
            Instant validatedAt,
            boolean invoiceEligible) {
    }

    public record VersionRequest(Integer expectedVersion) {
    }
}
