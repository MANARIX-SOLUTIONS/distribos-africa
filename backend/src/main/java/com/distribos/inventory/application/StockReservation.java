package com.distribos.inventory.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface StockReservation {

  Reservation reserve(
      UUID companyId,
      UUID warehouseId,
      UUID orderId,
      List<Demand> lines);

  void release(
      UUID companyId,
      UUID warehouseId,
      UUID orderId,
      List<Held> lines);

  record Demand(UUID orderLineId, UUID productId, BigDecimal baseQuantity) {
  }

  record Held(UUID orderLineId, UUID productId, BigDecimal reservedBaseQuantity) {
  }

  record LineResult(UUID orderLineId, BigDecimal reserved, BigDecimal backordered) {
  }

  record Reservation(List<LineResult> lines) {
  }
}
