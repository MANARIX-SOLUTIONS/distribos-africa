package com.distribos.delivery.infrastructure;

import com.distribos.delivery.domain.DeliveryStatus;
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
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "deliveries")
@Filter(name = CompanyFilter.NAME, condition = CompanyFilter.CONDITION)
public class DeliveryEntity extends TenantEntity {

  @Id
  private UUID id;

  @Column(name = "delivery_number", nullable = false, length = 32)
  private String deliveryNumber;

  @Column(name = "order_id", nullable = false)
  private UUID orderId;

  @Column(name = "warehouse_id", nullable = false)
  private UUID warehouseId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 32)
  private DeliveryStatus status;

  @Column(name = "assigned_driver_user_id")
  private UUID assignedDriverUserId;

  @Column(name = "delivered_at")
  private Instant deliveredAt;

  @Column(name = "received_by_name", length = 160)
  private String receivedByName;

  @Column(name = "pod_object_key", length = 512)
  private String podObjectKey;

  @Column(name = "validated_at")
  private Instant validatedAt;

  @Column(name = "cancelled_at")
  private Instant cancelledAt;

  @Version
  @Column(nullable = false)
  private int version;

  @OneToMany(mappedBy = "delivery", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("lineIndex ASC")
  @BatchSize(size = 50)
  private List<DeliveryLineEntity> lines = new ArrayList<>();

  protected DeliveryEntity() {
  }

  public static DeliveryEntity draft(
      UUID companyId,
      String deliveryNumber,
      UUID orderId,
      UUID warehouseId) {
    DeliveryEntity delivery = new DeliveryEntity();
    delivery.id = UUID.randomUUID();
    delivery.assignTenant(companyId);
    delivery.deliveryNumber = deliveryNumber;
    delivery.orderId = orderId;
    delivery.warehouseId = warehouseId;
    delivery.status = DeliveryStatus.DRAFT;
    return delivery;
  }

  public void clearLines() {
    lines.clear();
  }

  public void addLine(DeliveryLineEntity line) {
    lines.add(line);
  }

  public void assignDriver(UUID driverUserId) {
    this.assignedDriverUserId = driverUserId;
  }

  public void validate(
      Instant at,
      Instant deliveredAt,
      String receivedByName,
      String podObjectKey) {
    this.status = DeliveryStatus.VALIDATED;
    this.validatedAt = at;
    this.deliveredAt = deliveredAt;
    this.receivedByName = receivedByName;
    this.podObjectKey = podObjectKey;
  }

  public void cancel(Instant at) {
    this.status = DeliveryStatus.CANCELLED;
    this.cancelledAt = at;
  }

  public UUID getId() {
    return id;
  }

  public String getDeliveryNumber() {
    return deliveryNumber;
  }

  public UUID getOrderId() {
    return orderId;
  }

  public UUID getWarehouseId() {
    return warehouseId;
  }

  public DeliveryStatus getStatus() {
    return status;
  }

  public UUID getAssignedDriverUserId() {
    return assignedDriverUserId;
  }

  public Instant getDeliveredAt() {
    return deliveredAt;
  }

  public String getReceivedByName() {
    return receivedByName;
  }

  public String getPodObjectKey() {
    return podObjectKey;
  }

  public Instant getValidatedAt() {
    return validatedAt;
  }

  public Instant getCancelledAt() {
    return cancelledAt;
  }

  public int getVersion() {
    return version;
  }

  public List<DeliveryLineEntity> getLines() {
    return lines;
  }
}
