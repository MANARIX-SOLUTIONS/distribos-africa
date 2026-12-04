package com.distribos.inventory.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class InventoryPayloads {

    private InventoryPayloads() {
    }

    public record StockItemResponse(
            UUID productId,
            String physical,
            String reserved,
            String available) {
    }

    public record MovementResponse(
            UUID id,
            UUID warehouseId,
            UUID productId,
            String movementType,
            String quantity,
            String reason,
            UUID orderId,
            UUID orderLineId,
            UUID deliveryId,
            Instant createdAt) {
    }

    public record ReceiptRequest(
            @NotNull UUID warehouseId,
            @NotNull UUID productId,
            @NotNull BigDecimal quantity,
            @Size(max = 240) String reason) {
    }

    public record AdjustmentRequest(
            @NotNull UUID warehouseId,
            @NotNull UUID productId,
            @NotNull BigDecimal quantity,
            @NotBlank @Size(max = 240) String reason) {
    }
}
