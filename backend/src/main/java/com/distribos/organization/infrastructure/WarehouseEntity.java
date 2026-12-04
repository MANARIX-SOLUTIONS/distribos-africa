package com.distribos.organization.infrastructure;

import com.distribos.shared.persistence.CompanyFilter;
import com.distribos.shared.persistence.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "warehouses")
@Filter(name = CompanyFilter.NAME, condition = CompanyFilter.CONDITION)
public class WarehouseEntity extends TenantEntity {

  @Id
  private UUID id;

  @Column(nullable = false, length = 40)
  private String code;

  @Column(nullable = false, length = 160)
  private String name;

  @Column(length = 240)
  private String address;

  @Column(name = "manager_name", length = 160)
  private String managerName;

  @Column(name = "is_active", nullable = false)
  private boolean active;

  protected WarehouseEntity() {
  }

  public static WarehouseEntity create(
      UUID companyId,
      String code,
      String name,
      String address,
      String managerName) {
    WarehouseEntity warehouse = new WarehouseEntity();
    warehouse.id = UUID.randomUUID();
    warehouse.assignTenant(companyId);
    warehouse.code = code;
    warehouse.name = name;
    warehouse.address = address;
    warehouse.managerName = managerName;
    warehouse.active = true;
    return warehouse;
  }

  public void update(
      String code,
      String name,
      String address,
      String managerName,
      boolean active) {
    this.code = code;
    this.name = name;
    this.address = address;
    this.managerName = managerName;
    this.active = active;
  }

  public UUID getId() {
    return id;
  }

  public String getCode() {
    return code;
  }

  public String getName() {
    return name;
  }

  public String getAddress() {
    return address;
  }

  public String getManagerName() {
    return managerName;
  }

  public boolean isActive() {
    return active;
  }
}
