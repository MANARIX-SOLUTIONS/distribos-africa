package com.distribos.inventory.infrastructure;

import com.distribos.shared.persistence.CompanyFilter;
import com.distribos.shared.persistence.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "stock_balances")
@Filter(name = CompanyFilter.NAME, condition = CompanyFilter.CONDITION)
public class StockBalanceEntity extends TenantEntity {

  @Id
  private UUID id;

  @Column(name = "warehouse_id", nullable = false)
  private UUID warehouseId;

  @Column(name = "product_id", nullable = false)
  private UUID productId;

  @Column(name = "physical_qty", nullable = false, precision = 19, scale = 4)
  private BigDecimal physicalQty;

  @Column(name = "reserved_qty", nullable = false, precision = 19, scale = 4)
  private BigDecimal reservedQty;

  protected StockBalanceEntity() {
  }

  public static StockBalanceEntity empty(UUID companyId, UUID warehouseId, UUID productId) {
    StockBalanceEntity balance = new StockBalanceEntity();
    balance.id = UUID.randomUUID();
    balance.assignTenant(companyId);
    balance.warehouseId = warehouseId;
    balance.productId = productId;
    balance.physicalQty = BigDecimal.ZERO.setScale(4);
    balance.reservedQty = BigDecimal.ZERO.setScale(4);
    return balance;
  }

  public void addPhysical(BigDecimal quantity) {
    physicalQty = physicalQty.add(quantity);
  }

  public void reserve(BigDecimal quantity) {
    reservedQty = reservedQty.add(quantity);
  }

  public void release(BigDecimal quantity) {
    reservedQty = reservedQty.subtract(quantity);
  }

  public void ship(BigDecimal physical, BigDecimal reserved) {
    physicalQty = physicalQty.subtract(physical);
    reservedQty = reservedQty.subtract(reserved);
  }

  public BigDecimal available() {
    return physicalQty.subtract(reservedQty);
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

  public BigDecimal getPhysicalQty() {
    return physicalQty;
  }

  public BigDecimal getReservedQty() {
    return reservedQty;
  }
}
