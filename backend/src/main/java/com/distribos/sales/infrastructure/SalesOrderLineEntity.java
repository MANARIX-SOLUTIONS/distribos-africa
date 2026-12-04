package com.distribos.sales.infrastructure;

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
@Table(name = "sales_order_lines")
@Filter(name = CompanyFilter.NAME, condition = CompanyFilter.CONDITION)
public class SalesOrderLineEntity extends TenantEntity {

  @Id
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "order_id", nullable = false)
  private SalesOrderEntity order;

  @Column(name = "line_index", nullable = false)
  private int lineIndex;

  @Column(name = "product_id", nullable = false)
  private UUID productId;

  @Column(name = "product_unit_id", nullable = false)
  private UUID productUnitId;

  @Column(name = "unit_code", nullable = false, length = 40)
  private String unitCode;

  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal quantity;

  @Column(name = "conversion_factor", nullable = false, precision = 19, scale = 4)
  private BigDecimal conversionFactor;

  @Column(name = "base_quantity", nullable = false, precision = 19, scale = 4)
  private BigDecimal baseQuantity;

  @Column(name = "reserved_base_quantity", nullable = false, precision = 19, scale = 4)
  private BigDecimal reservedBaseQuantity;

  @Column(name = "backordered_base_quantity", nullable = false, precision = 19, scale = 4)
  private BigDecimal backorderedBaseQuantity;

  @Column(name = "delivered_base_quantity", nullable = false, precision = 19, scale = 4)
  private BigDecimal deliveredBaseQuantity;

  @Column(name = "unit_price", nullable = false, precision = 19, scale = 4)
  private BigDecimal unitPrice;

  @Column(name = "discount_amount", nullable = false, precision = 19, scale = 4)
  private BigDecimal discountAmount;

  @Column(name = "line_total", nullable = false, precision = 19, scale = 4)
  private BigDecimal lineTotal;

  protected SalesOrderLineEntity() {
  }

  public static SalesOrderLineEntity create(
      SalesOrderEntity order,
      int lineIndex,
      UUID productId,
      UUID productUnitId,
      String unitCode,
      BigDecimal quantity,
      BigDecimal conversionFactor,
      BigDecimal baseQuantity,
      BigDecimal unitPrice,
      BigDecimal discountAmount,
      BigDecimal lineTotal) {
    SalesOrderLineEntity line = new SalesOrderLineEntity();
    line.id = UUID.randomUUID();
    line.assignTenant(order.getCompanyId());
    line.order = order;
    line.lineIndex = lineIndex;
    line.productId = productId;
    line.productUnitId = productUnitId;
    line.unitCode = unitCode;
    line.quantity = quantity;
    line.conversionFactor = conversionFactor;
    line.baseQuantity = baseQuantity;
    line.unitPrice = unitPrice;
    line.discountAmount = discountAmount;
    line.lineTotal = lineTotal;
    line.reservedBaseQuantity = BigDecimal.ZERO.setScale(4);
    line.backorderedBaseQuantity = BigDecimal.ZERO.setScale(4);
    line.deliveredBaseQuantity = BigDecimal.ZERO.setScale(4);
    return line;
  }

  public void reserve(BigDecimal reserved, BigDecimal backordered) {
    this.reservedBaseQuantity = reserved;
    this.backorderedBaseQuantity = backordered;
  }

  public void clearReservation() {
    this.reservedBaseQuantity = BigDecimal.ZERO.setScale(4);
    this.backorderedBaseQuantity = BigDecimal.ZERO.setScale(4);
  }

  public void applyShipment(BigDecimal shippedBase, BigDecimal reservedConsumed) {
    BigDecimal shipped = shippedBase;
    BigDecimal reserved = reservedConsumed;
    this.deliveredBaseQuantity = this.deliveredBaseQuantity.add(shipped);
    this.reservedBaseQuantity = this.reservedBaseQuantity.subtract(reserved);
    BigDecimal backorderConsume = shipped.subtract(reserved);
    this.backorderedBaseQuantity = this.backorderedBaseQuantity.subtract(backorderConsume);
  }

  public BigDecimal remainingBaseQuantity() {
    return baseQuantity.subtract(deliveredBaseQuantity);
  }

  public UUID getId() {
    return id;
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

  public BigDecimal getQuantity() {
    return quantity;
  }

  public BigDecimal getConversionFactor() {
    return conversionFactor;
  }

  public BigDecimal getBaseQuantity() {
    return baseQuantity;
  }

  public BigDecimal getReservedBaseQuantity() {
    return reservedBaseQuantity;
  }

  public BigDecimal getBackorderedBaseQuantity() {
    return backorderedBaseQuantity;
  }

  public BigDecimal getDeliveredBaseQuantity() {
    return deliveredBaseQuantity;
  }

  public BigDecimal getUnitPrice() {
    return unitPrice;
  }

  public BigDecimal getDiscountAmount() {
    return discountAmount;
  }

  public BigDecimal getLineTotal() {
    return lineTotal;
  }
}
