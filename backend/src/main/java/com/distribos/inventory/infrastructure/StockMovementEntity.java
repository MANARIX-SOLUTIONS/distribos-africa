package com.distribos.inventory.infrastructure;

import com.distribos.inventory.domain.MovementType;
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
@Table(name = "stock_movements")
@Filter(name = CompanyFilter.NAME, condition = CompanyFilter.CONDITION)
public class StockMovementEntity extends TenantEntity {

  @Id
  private UUID id;

  @Column(name = "warehouse_id", nullable = false)
  private UUID warehouseId;

  @Column(name = "product_id", nullable = false)
  private UUID productId;

  @Enumerated(EnumType.STRING)
  @Column(name = "movement_type", nullable = false, length = 32)
  private MovementType movementType;

  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal quantity;

  @Column(length = 240)
  private String reason;

  @Column(name = "order_id")
  private UUID orderId;

  @Column(name = "order_line_id")
  private UUID orderLineId;

  @Column(name = "delivery_id")
  private UUID deliveryId;

  protected StockMovementEntity() {
  }

  public static StockMovementEntity record(
      UUID companyId,
      UUID warehouseId,
      UUID productId,
      MovementType movementType,
      BigDecimal quantity,
      String reason,
      UUID orderId,
      UUID orderLineId) {
    return record(
        companyId,
        warehouseId,
        productId,
        movementType,
        quantity,
        reason,
        orderId,
        orderLineId,
        null);
  }

  public static StockMovementEntity record(
      UUID companyId,
      UUID warehouseId,
      UUID productId,
      MovementType movementType,
      BigDecimal quantity,
      String reason,
      UUID orderId,
      UUID orderLineId,
      UUID deliveryId) {
    StockMovementEntity movement = new StockMovementEntity();
    movement.id = UUID.randomUUID();
    movement.assignTenant(companyId);
    movement.warehouseId = warehouseId;
    movement.productId = productId;
    movement.movementType = movementType;
    movement.quantity = quantity;
    movement.reason = reason;
    movement.orderId = orderId;
    movement.orderLineId = orderLineId;
    movement.deliveryId = deliveryId;
    return movement;
  }

  public UUID getId() {
    return id;
  }

  public UUID getWarehouseId() {
    return warehouseId;
  }

  public UUID getProductId() {
    return productId;
  }

  public MovementType getMovementType() {
    return movementType;
  }

  public BigDecimal getQuantity() {
    return quantity;
  }

  public String getReason() {
    return reason;
  }

  public UUID getOrderId() {
    return orderId;
  }

  public UUID getOrderLineId() {
    return orderLineId;
  }

  public UUID getDeliveryId() {
    return deliveryId;
  }
}
