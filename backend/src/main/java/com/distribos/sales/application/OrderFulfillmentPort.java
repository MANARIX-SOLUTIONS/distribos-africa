package com.distribos.sales.application;

import com.distribos.sales.domain.OrderStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface OrderFulfillmentPort {

  FulfillmentOrder requireDeliverable(UUID companyId, UUID orderId);

  FulfillmentOrder lockDeliverable(UUID companyId, UUID orderId);

  void markPreparing(UUID companyId, UUID orderId);

  void applyValidatedShipment(
      UUID companyId,
      UUID orderId,
      List<LineShipment> shipments);

  
  void restoreAfterDraftCancelled(
      UUID companyId,
      UUID orderId,
      boolean hasOpenDrafts,
      boolean hasValidatedDeliveries);

  record FulfillmentOrder(
      UUID id,
      UUID warehouseId,
      OrderStatus status,
      List<FulfillmentLine> lines) {
  }

  record FulfillmentLine(
      UUID id,
      UUID productId,
      UUID productUnitId,
      String unitCode,
      BigDecimal quantity,
      BigDecimal conversionFactor,
      BigDecimal baseQuantity,
      BigDecimal reservedBaseQuantity,
      BigDecimal backorderedBaseQuantity,
      BigDecimal deliveredBaseQuantity) {

    public BigDecimal remainingBaseQuantity() {
      return baseQuantity.subtract(deliveredBaseQuantity);
    }
  }

  record LineShipment(
      UUID orderLineId,
      BigDecimal shippedBaseQuantity,
      BigDecimal reservedConsumed) {
  }
}
