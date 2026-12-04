package com.distribos.sales.application;

import com.distribos.sales.domain.OrderStatus;
import com.distribos.sales.infrastructure.SalesOrderEntity;
import com.distribos.sales.infrastructure.SalesOrderLineEntity;
import com.distribos.sales.infrastructure.SalesOrderRepository;
import com.distribos.shared.exception.ApiErrors;
import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderFulfillmentService implements OrderFulfillmentPort {

  private static final EnumSet<OrderStatus> DELIVERABLE = EnumSet.of(
      OrderStatus.APPROVED,
      OrderStatus.PREPARING,
      OrderStatus.PARTIALLY_DELIVERED);

  private final SalesOrderRepository orders;

  public OrderFulfillmentService(SalesOrderRepository orders) {
    this.orders = orders;
  }

  @Override
  @Transactional(readOnly = true)
  public FulfillmentOrder requireDeliverable(UUID companyId, UUID orderId) {
    return toFulfillment(requireDeliverableEntity(orderId, companyId, false));
  }

  @Override
  @Transactional
  public FulfillmentOrder lockDeliverable(UUID companyId, UUID orderId) {
    return toFulfillment(requireDeliverableEntity(orderId, companyId, true));
  }

  @Override
  @Transactional
  public void markPreparing(UUID companyId, UUID orderId) {
    SalesOrderEntity order = requireDeliverableEntity(orderId, companyId, true);
    if (order.getStatus() == OrderStatus.APPROVED) {
      order.markPreparing();
    }
  }

  @Override
  @Transactional
  public void applyValidatedShipment(
      UUID companyId,
      UUID orderId,
      List<LineShipment> shipments) {
    SalesOrderEntity order = requireDeliverableEntity(orderId, companyId, true);
    Map<UUID, SalesOrderLineEntity> lines = order.getLines().stream()
        .collect(Collectors.toMap(SalesOrderLineEntity::getId, Function.identity()));
    for (LineShipment shipment : shipments) {
      SalesOrderLineEntity line = lines.get(shipment.orderLineId());
      if (line == null) {
        throw ApiErrors.validation("Cette ligne de commande est inconnue.");
      }
      BigDecimal remaining = line.remainingBaseQuantity();
      if (shipment.shippedBaseQuantity().compareTo(remaining) > 0) {
        throw ApiErrors.orderQuantityExceeded();
      }
      if (shipment.reservedConsumed().compareTo(line.getReservedBaseQuantity()) > 0) {
        throw ApiErrors.validation("La réservation consommée dépasse le stock réservé.");
      }
      BigDecimal backorderConsume = shipment.shippedBaseQuantity()
          .subtract(shipment.reservedConsumed());
      if (backorderConsume.compareTo(line.getBackorderedBaseQuantity()) > 0) {
        throw ApiErrors.validation("La quantité livrée dépasse le reliquat réservé.");
      }
      line.applyShipment(shipment.shippedBaseQuantity(), shipment.reservedConsumed());
    }
    boolean fullyDelivered = order.getLines().stream()
        .allMatch(line -> line.remainingBaseQuantity().signum() == 0);
    if (fullyDelivered) {
      order.markDelivered();
    } else {
      order.markPartiallyDelivered();
    }
  }

  @Override
  @Transactional
  public void restoreAfterDraftCancelled(
      UUID companyId,
      UUID orderId,
      boolean hasOpenDrafts,
      boolean hasValidatedDeliveries) {
    SalesOrderEntity order = orders.lockByIdAndCompanyId(orderId, companyId)
        .orElseThrow(ApiErrors::notFound);
    if (hasOpenDrafts) {
      return;
    }
    if (hasValidatedDeliveries) {
      order.markPartiallyDelivered();
      return;
    }
    if (order.getStatus() == OrderStatus.PREPARING) {
      order.restoreApproved();
    }
  }

  private SalesOrderEntity requireDeliverableEntity(
      UUID orderId,
      UUID companyId,
      boolean lock) {
    SalesOrderEntity order = lock
        ? orders.lockByIdAndCompanyId(orderId, companyId).orElseThrow(ApiErrors::notFound)
        : orders.findByIdAndCompanyId(orderId, companyId).orElseThrow(ApiErrors::notFound);
    if (!DELIVERABLE.contains(order.getStatus())) {
      throw ApiErrors.conflict(
          "Seule une commande confirmée peut générer une livraison.");
    }
    return order;
  }

  private static FulfillmentOrder toFulfillment(SalesOrderEntity order) {
    return new FulfillmentOrder(
        order.getId(),
        order.getWarehouseId(),
        order.getStatus(),
        order.getLines().stream().map(OrderFulfillmentService::toLine).toList());
  }

  private static FulfillmentLine toLine(SalesOrderLineEntity line) {
    return new FulfillmentLine(
        line.getId(),
        line.getProductId(),
        line.getProductUnitId(),
        line.getUnitCode(),
        line.getQuantity(),
        line.getConversionFactor(),
        line.getBaseQuantity(),
        line.getReservedBaseQuantity(),
        line.getBackorderedBaseQuantity(),
        line.getDeliveredBaseQuantity());
  }
}
