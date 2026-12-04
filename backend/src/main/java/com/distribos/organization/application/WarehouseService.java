package com.distribos.organization.application;

import com.distribos.organization.api.OrganizationPayloads.SaveWarehouseRequest;
import com.distribos.organization.api.OrganizationPayloads.WarehouseResponse;
import com.distribos.organization.infrastructure.WarehouseEntity;
import com.distribos.organization.infrastructure.WarehouseRepository;
import com.distribos.shared.api.PageResponse;
import com.distribos.shared.api.Pages;
import com.distribos.shared.exception.ApiErrors;
import com.distribos.shared.security.AccessGuard;
import com.distribos.shared.security.Permission;
import com.distribos.shared.text.TextValues;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WarehouseService {

  private final AccessGuard accessGuard;
  private final WarehouseRepository warehouses;

  public WarehouseService(AccessGuard accessGuard, WarehouseRepository warehouses) {
    this.accessGuard = accessGuard;
    this.warehouses = warehouses;
  }

  @Transactional(readOnly = true)
  public PageResponse<WarehouseResponse> list(int page, int size, String query) {
    UUID companyId = accessGuard.companyId(Permission.WAREHOUSES_READ);
    Page<WarehouseEntity> result = warehouses.search(
        companyId,
        Pages.term(query),
        Pages.request(page, size));
    return Pages.of(result.map(WarehouseService::toResponse));
  }

  @Transactional(readOnly = true)
  public WarehouseResponse get(UUID warehouseId) {
    UUID companyId = accessGuard.companyId(Permission.WAREHOUSES_READ);
    return toResponse(load(warehouseId, companyId));
  }

  @Transactional
  public WarehouseResponse create(SaveWarehouseRequest request) {
    UUID companyId = accessGuard.companyId(Permission.WAREHOUSES_WRITE);
    String code = TextValues.code(request.code());
    if (warehouses.existsByCompanyIdAndCode(companyId, code)) {
      throw ApiErrors.conflict("Ce code dépôt existe déjà.");
    }
    WarehouseEntity warehouse = warehouses.save(WarehouseEntity.create(
        companyId,
        code,
        request.name().trim(),
        TextValues.optional(request.address()),
        TextValues.optional(request.managerName())));
    return toResponse(warehouse);
  }

  @Transactional
  public WarehouseResponse update(UUID warehouseId, SaveWarehouseRequest request) {
    UUID companyId = accessGuard.companyId(Permission.WAREHOUSES_WRITE);
    WarehouseEntity warehouse = load(warehouseId, companyId);
    String code = TextValues.code(request.code());
    if (!warehouse.getCode().equals(code)
        && warehouses.existsByCompanyIdAndCode(companyId, code)) {
      throw ApiErrors.conflict("Ce code dépôt existe déjà.");
    }
    boolean active = request.isActive() == null || request.isActive();
    warehouse.update(
        code,
        request.name().trim(),
        TextValues.optional(request.address()),
        TextValues.optional(request.managerName()),
        active);
    return toResponse(warehouse);
  }

  private WarehouseEntity load(UUID warehouseId, UUID companyId) {
    return warehouses.findByIdAndCompanyId(warehouseId, companyId)
        .orElseThrow(ApiErrors::notFound);
  }

  private static WarehouseResponse toResponse(WarehouseEntity warehouse) {
    return new WarehouseResponse(
        warehouse.getId(),
        warehouse.getCode(),
        warehouse.getName(),
        warehouse.getAddress(),
        warehouse.getManagerName(),
        warehouse.isActive(),
        warehouse.getCreatedAt());
  }
}
