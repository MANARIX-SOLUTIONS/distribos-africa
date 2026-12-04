package com.distribos.sales.infrastructure;

import com.distribos.sales.domain.OrderStatus;
import com.distribos.shared.persistence.CompanyFilter;
import com.distribos.shared.persistence.TenantEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "sales_orders")
@Filter(name = CompanyFilter.NAME, condition = CompanyFilter.CONDITION)
public class SalesOrderEntity extends TenantEntity {

  @Id
  private UUID id;

  @Column(name = "order_number", nullable = false, length = 32)
  private String orderNumber;

  @Column(name = "customer_id", nullable = false)
  private UUID customerId;

  @Column(name = "warehouse_id", nullable = false)
  private UUID warehouseId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 32)
  private OrderStatus status;

  @Column(name = "requested_delivery_date")
  private LocalDate requestedDeliveryDate;

  @Column(name = "currency_code", nullable = false, length = 3)
  private String currencyCode;

  @Column(name = "subtotal_amount", nullable = false, precision = 19, scale = 4)
  private BigDecimal subtotalAmount;

  @Column(name = "discount_amount", nullable = false, precision = 19, scale = 4)
  private BigDecimal discountAmount;

  @Column(name = "total_amount", nullable = false, precision = 19, scale = 4)
  private BigDecimal totalAmount;

  @Version
  @Column(nullable = false)
  private int version;

  @Column(name = "submitted_at")
  private Instant submittedAt;

  @Column(name = "approved_at")
  private Instant approvedAt;

  @Column(name = "cancelled_at")
  private Instant cancelledAt;

  @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("lineIndex ASC")
  @BatchSize(size = 50)
  private List<SalesOrderLineEntity> lines = new ArrayList<>();

  protected SalesOrderEntity() {
  }

  public static SalesOrderEntity draft(
      UUID companyId,
      String orderNumber,
      UUID customerId,
      UUID warehouseId,
      LocalDate requestedDeliveryDate,
      String currencyCode) {
    SalesOrderEntity order = new SalesOrderEntity();
    order.id = UUID.randomUUID();
    order.assignTenant(companyId);
    order.orderNumber = orderNumber;
    order.customerId = customerId;
    order.warehouseId = warehouseId;
    order.status = OrderStatus.DRAFT;
    order.requestedDeliveryDate = requestedDeliveryDate;
    order.currencyCode = currencyCode;
    order.subtotalAmount = BigDecimal.ZERO.setScale(4);
    order.discountAmount = BigDecimal.ZERO.setScale(4);
    order.totalAmount = BigDecimal.ZERO.setScale(4);
    return order;
  }

  public void replaceHeader(UUID customerId, UUID warehouseId, LocalDate requestedDeliveryDate) {
    this.customerId = customerId;
    this.warehouseId = warehouseId;
    this.requestedDeliveryDate = requestedDeliveryDate;
  }

  public void clearLines() {
    lines.clear();
  }

  public void addLine(SalesOrderLineEntity line) {
    lines.add(line);
  }

  public void applyTotals(BigDecimal subtotal, BigDecimal discount, BigDecimal total) {
    this.subtotalAmount = subtotal;
    this.discountAmount = discount;
    this.totalAmount = total;
  }

  public void submit(Instant at) {
    status = OrderStatus.SUBMITTED;
    submittedAt = at;
  }

  public void approve(Instant at) {
    status = OrderStatus.APPROVED;
    approvedAt = at;
  }

  public void cancel(Instant at) {
    status = OrderStatus.CANCELLED;
    cancelledAt = at;
  }

  public void markPreparing() {
    status = OrderStatus.PREPARING;
  }

  public void markPartiallyDelivered() {
    status = OrderStatus.PARTIALLY_DELIVERED;
  }

  public void markDelivered() {
    status = OrderStatus.DELIVERED;
  }

  public void restoreApproved() {
    status = OrderStatus.APPROVED;
  }

  public UUID getId() {
    return id;
  }

  public String getOrderNumber() {
    return orderNumber;
  }

  public UUID getCustomerId() {
    return customerId;
  }

  public UUID getWarehouseId() {
    return warehouseId;
  }

  public OrderStatus getStatus() {
    return status;
  }

  public LocalDate getRequestedDeliveryDate() {
    return requestedDeliveryDate;
  }

  public String getCurrencyCode() {
    return currencyCode;
  }

  public BigDecimal getSubtotalAmount() {
    return subtotalAmount;
  }

  public BigDecimal getDiscountAmount() {
    return discountAmount;
  }

  public BigDecimal getTotalAmount() {
    return totalAmount;
  }

  public int getVersion() {
    return version;
  }

  public Instant getSubmittedAt() {
    return submittedAt;
  }

  public Instant getApprovedAt() {
    return approvedAt;
  }

  public Instant getCancelledAt() {
    return cancelledAt;
  }

  public List<SalesOrderLineEntity> getLines() {
    return lines;
  }
}
