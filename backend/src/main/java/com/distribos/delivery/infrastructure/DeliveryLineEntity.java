package com.distribos.delivery.infrastructure;

import com.distribos.shared.persistence.CompanyFilter;
import com.distribos.shared.persistence.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "delivery_lines")
@Filter(name = CompanyFilter.NAME, condition = CompanyFilter.CONDITION)
public class DeliveryLineEntity extends TenantEntity {

  @Id
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "delivery_id", nullable = false)
  private DeliveryEntity delivery;

  @Column(name = "order_line_id", nullable = false)
  private UUID orderLineId;

  @Column(name = "line_index", nullable = false)
  private int lineIndex;

  @Column(name = "product_id", nullable = false)
  private UUID productId;

  @Column(name = "product_unit_id", nullable = false)
  private UUID productUnitId;

  @Column(name = "unit_code", nullable = false, length = 40)
  private String unitCode;

  @Column(name = "planned_quantity", nullable = false, precision = 19, scale = 4)
  private BigDecimal plannedQuantity;

  @Column(name = "delivered_quantity", precision = 19, scale = 4)
  private BigDecimal deliveredQuantity;

  @Column(name = "conversion_factor", nullable = false, precision = 19, scale = 4)
  private BigDecimal conversionFactor;

  @Column(name = "planned_base_quantity", nullable = false, precision = 19, scale = 4)
  private BigDecimal plannedBaseQuantity;

  @Column(name = "delivered_base_quantity", precision = 19, scale = 4)
  private BigDecimal deliveredBaseQuantity;

  protected DeliveryLineEntity() {
  }

  public static DeliveryLineEntity plan(
      DeliveryEntity delivery,
      int lineIndex,
      UUID orderLineId,
      UUID productId,
      UUID productUnitId,
      String unitCode,
      BigDecimal plannedQuantity,
      BigDecimal conversionFactor,
      BigDecimal plannedBaseQuantity) {
    DeliveryLineEntity line = new DeliveryLineEntity();
    line.id = UUID.randomUUID();
    line.assignTenant(delivery.getCompanyId());
    line.delivery = delivery;
    line.lineIndex = lineIndex;
    line.orderLineId = orderLineId;
    line.productId = productId;
    line.productUnitId = productUnitId;
    line.unitCode = unitCode;
    line.plannedQuantity = plannedQuantity;
    line.conversionFactor = conversionFactor;
    line.plannedBaseQuantity = plannedBaseQuantity;
    return line;
  }

  public void replacePlan(
      BigDecimal plannedQuantity,
      BigDecimal plannedBaseQuantity) {
    this.plannedQuantity = plannedQuantity;
    this.plannedBaseQuantity = plannedBaseQuantity;
  }

  public void confirmDelivery(BigDecimal deliveredQuantity, BigDecimal deliveredBaseQuantity) {
    this.deliveredQuantity = deliveredQuantity;
    this.deliveredBaseQuantity = deliveredBaseQuantity;
  }

  public UUID getId() {
    return id;
  }

  public UUID getOrderLineId() {
    return orderLineId;
  }

  public int getLineIndex() {
    return lineIndex;
  }

  public UUID getProductId() {
    return productId;
  }

  public UUID getProductUnitId() {
    return productUnitId;
  }

  public String getUnitCode() {
    return unitCode;
  }

  public BigDecimal getPlannedQuantity() {
    return plannedQuantity;
  }

  public BigDecimal getDeliveredQuantity() {
    return deliveredQuantity;
  }

  public BigDecimal getConversionFactor() {
    return conversionFactor;
  }

  public BigDecimal getPlannedBaseQuantity() {
    return plannedBaseQuantity;
  }

  public BigDecimal getDeliveredBaseQuantity() {
    return deliveredBaseQuantity;
  }
}
