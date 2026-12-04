package com.distribos.sales.infrastructure;

import com.distribos.shared.persistence.CompanyFilter;
import com.distribos.shared.persistence.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "order_numbers")
@Filter(name = CompanyFilter.NAME, condition = CompanyFilter.CONDITION)
public class OrderNumberEntity extends TenantEntity {

  @Id
  private UUID id;

  @Column(nullable = false)
  private int year;

  @Column(name = "last_value", nullable = false)
  private int lastValue;

  protected OrderNumberEntity() {
  }

  public int next() {
    lastValue += 1;
    return lastValue;
  }

  public int getYear() {
    return year;
  }
}
