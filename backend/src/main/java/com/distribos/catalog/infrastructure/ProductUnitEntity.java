package com.distribos.catalog.infrastructure;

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
@Table(name = "product_units")
@Filter(name = CompanyFilter.NAME, condition = CompanyFilter.CONDITION)
public class ProductUnitEntity extends TenantEntity {

  @Id
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "product_id", nullable = false)
  private ProductEntity product;

  @Column(nullable = false, length = 40)
  private String code;

  @Column(nullable = false, length = 80)
  private String name;

  @Column(name = "conversion_factor", nullable = false, precision = 19, scale = 4)
  private BigDecimal conversionFactor;

  @Column(name = "is_base", nullable = false)
  private boolean base;

  @Column(name = "sale_price", precision = 19, scale = 4)
  private BigDecimal salePrice;

  @Column(name = "is_active", nullable = false)
  private boolean active;

  protected ProductUnitEntity() {
  }

  public static ProductUnitEntity create(
      ProductEntity product,
      String code,
      String name,
      BigDecimal conversionFactor,
      boolean base,
      BigDecimal salePrice) {
    ProductUnitEntity unit = new ProductUnitEntity();
    unit.id = UUID.randomUUID();
    unit.assignTenant(product.getCompanyId());
    unit.product = product;
    unit.code = code;
    unit.name = name;
    unit.conversionFactor = conversionFactor;
    unit.base = base;
    unit.salePrice = salePrice;
    unit.active = true;
    return unit;
  }

  public UUID getId() {
    return id;
  }

  public ProductEntity getProduct() {
    return product;
  }

  public String getCode() {
    return code;
  }

  public String getName() {
    return name;
  }

  public BigDecimal getConversionFactor() {
    return conversionFactor;
  }

  public boolean isBase() {
    return base;
  }

  public BigDecimal getSalePrice() {
    return salePrice;
  }

  public boolean isActive() {
    return active;
  }
}
