package com.distribos.catalog.infrastructure;

import com.distribos.shared.persistence.CompanyFilter;
import com.distribos.shared.persistence.TenantEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "products")
@Filter(name = CompanyFilter.NAME, condition = CompanyFilter.CONDITION)
public class ProductEntity extends TenantEntity {

  @Id
  private UUID id;

  @Column(nullable = false, length = 40)
  private String sku;

  @Column(nullable = false, length = 160)
  private String name;

  @Column(length = 500)
  private String description;

  @Column(length = 80)
  private String category;

  @Column(name = "base_unit", nullable = false, length = 40)
  private String baseUnit;

  @Column(name = "sale_price", nullable = false, precision = 19, scale = 4)
  private BigDecimal salePrice;

  @Column(name = "currency_code", nullable = false, length = 3)
  private String currencyCode;

  @Column(name = "stock_alert_threshold", nullable = false, precision = 19, scale = 4)
  private BigDecimal stockAlertThreshold;

  @Column(name = "is_active", nullable = false)
  private boolean active;

  @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("base DESC, code ASC")
  @BatchSize(size = 50)
  private List<ProductUnitEntity> units = new ArrayList<>();

  protected ProductEntity() {
  }

  public static ProductEntity create(
      UUID companyId,
      String sku,
      String name,
      String description,
      String category,
      BigDecimal salePrice,
      String currencyCode,
      BigDecimal stockAlertThreshold) {
    ProductEntity product = new ProductEntity();
    product.id = UUID.randomUUID();
    product.assignTenant(companyId);
    product.sku = sku;
    product.name = name;
    product.description = description;
    product.category = category;
    product.salePrice = salePrice;
    product.currencyCode = currencyCode;
    product.stockAlertThreshold = stockAlertThreshold;
    product.active = true;
    product.baseUnit = "UNIT";
    return product;
  }

  public void update(
      String sku,
      String name,
      String description,
      String category,
      BigDecimal salePrice,
      BigDecimal stockAlertThreshold,
      boolean active) {
    this.sku = sku;
    this.name = name;
    this.description = description;
    this.category = category;
    this.salePrice = salePrice;
    this.stockAlertThreshold = stockAlertThreshold;
    this.active = active;
  }

  public void addUnit(ProductUnitEntity unit) {
    units.add(unit);
  }

  public void clearUnits() {
    units.clear();
  }

  public void assignBaseUnit(String baseUnit) {
    this.baseUnit = baseUnit;
  }

  public UUID getId() {
    return id;
  }

  public String getSku() {
    return sku;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public String getCategory() {
    return category;
  }

  public String getBaseUnit() {
    return baseUnit;
  }

  public BigDecimal getSalePrice() {
    return salePrice;
  }

  public String getCurrencyCode() {
    return currencyCode;
  }

  public BigDecimal getStockAlertThreshold() {
    return stockAlertThreshold;
  }

  public boolean isActive() {
    return active;
  }

  public List<ProductUnitEntity> getUnits() {
    return units;
  }
}
