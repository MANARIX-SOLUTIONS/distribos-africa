package com.distribos.organization.api;

import com.distribos.organization.api.OrganizationPayloads.SaveWarehouseRequest;
import com.distribos.organization.api.OrganizationPayloads.WarehouseResponse;
import com.distribos.organization.application.WarehouseService;
import com.distribos.shared.api.PageResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/warehouses")
public class WarehouseController {

  private final WarehouseService warehouses;

  public WarehouseController(WarehouseService warehouses) {
    this.warehouses = warehouses;
  }

  @GetMapping
  public PageResponse<WarehouseResponse> list(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "") String q) {
    return warehouses.list(page, size, q);
  }

  @GetMapping("/{warehouseId}")
  public WarehouseResponse get(@PathVariable UUID warehouseId) {
    return warehouses.get(warehouseId);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public WarehouseResponse create(@Valid @RequestBody SaveWarehouseRequest request) {
    return warehouses.create(request);
  }

  @PatchMapping("/{warehouseId}")
  public WarehouseResponse update(
      @PathVariable UUID warehouseId,
      @Valid @RequestBody SaveWarehouseRequest request) {
    return warehouses.update(warehouseId, request);
  }
}
