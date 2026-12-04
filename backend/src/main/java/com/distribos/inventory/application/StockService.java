package com.distribos.inventory.application;

import static com.distribos.inventory.api.InventoryPayloads.AdjustmentRequest;
import static com.distribos.inventory.api.InventoryPayloads.MovementResponse;
import static com.distribos.inventory.api.InventoryPayloads.ReceiptRequest;
import static com.distribos.inventory.api.InventoryPayloads.StockItemResponse;

import com.distribos.catalog.application.SaleUnitLookup;
import com.distribos.inventory.application.StockReservation.Demand;
import com.distribos.inventory.application.StockReservation.Held;
import com.distribos.inventory.application.StockReservation.LineResult;
import com.distribos.inventory.application.StockReservation.Reservation;
import com.distribos.inventory.application.StockReservation.Shipment;
import com.distribos.inventory.domain.MovementType;
import com.distribos.inventory.infrastructure.StockBalanceEntity;
import com.distribos.inventory.infrastructure.StockBalanceRepository;
import com.distribos.inventory.infrastructure.StockMovementEntity;
import com.distribos.inventory.infrastructure.StockMovementRepository;
import com.distribos.organization.application.ActiveWarehouseLookup;
import com.distribos.shared.api.PageResponse;
import com.distribos.shared.api.Pages;
import com.distribos.shared.exception.ApiErrors;
import com.distribos.shared.persistence.DecimalValues;
import com.distribos.shared.security.AccessGuard;
import com.distribos.shared.security.Permission;
import com.distribos.shared.text.TextValues;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockService implements StockReservation {

  private final AccessGuard accessGuard;
  private final StockBalanceRepository balances;
  private final StockMovementRepository movements;
  private final SaleUnitLookup catalog;
  private final ActiveWarehouseLookup warehouses;

  public StockService(
      AccessGuard accessGuard,
      StockBalanceRepository balances,
      StockMovementRepository movements,
      SaleUnitLookup catalog,
      ActiveWarehouseLookup warehouses) {
    this.accessGuard = accessGuard;
    this.balances = balances;
    this.movements = movements;
    this.catalog = catalog;
    this.warehouses = warehouses;
  }

  @Transactional(readOnly = true)
  public PageResponse<StockItemResponse> list(UUID warehouseId, int page, int size) {
    UUID companyId = accessGuard.companyId(Permission.STOCK_READ);
    requireWarehouse(companyId, warehouseId);
    Page<StockBalanceEntity> result = balances.search(
        companyId,
        warehouseId,
        Pages.request(page, size));
    return Pages.of(result.map(StockService::toItem));
  }

  @Transactional(readOnly = true)
  public PageResponse<MovementResponse> movements(
      UUID warehouseId,
      UUID productId,
      int page,
      int size) {
    UUID companyId = accessGuard.companyId(Permission.STOCK_READ);
    if (warehouseId != null) {
      requireWarehouse(companyId, warehouseId);
    }
    Page<StockMovementEntity> result = movements.search(
        companyId,
        warehouseId,
        productId,
        Pages.request(page, size));
    return Pages.of(result.map(StockService::toMovement));
  }

  @Transactional
  public StockItemResponse receive(ReceiptRequest request) {
    UUID companyId = accessGuard.companyId(Permission.STOCK_WRITE);
    BigDecimal quantity = positive(request.quantity());
    requireWarehouse(companyId, request.warehouseId());
    requireProduct(companyId, request.productId());
    StockBalanceEntity balance = lockBalance(
        companyId,
        request.warehouseId(),
        request.productId());
    balance.addPhysical(quantity);
    movements.save(StockMovementEntity.record(
        companyId,
        request.warehouseId(),
        request.productId(),
        MovementType.RECEIPT,
        quantity,
        TextValues.optional(request.reason()),
        null,
        null));
    return toItem(balance);
  }

  @Transactional
  public StockItemResponse adjust(AdjustmentRequest request) {
    UUID companyId = accessGuard.companyId(Permission.STOCK_WRITE);
    BigDecimal quantity = DecimalValues.stock(request.quantity());
    if (quantity.signum() == 0) {
      throw ApiErrors.validation("La quantité d'ajustement doit être différente de zéro.");
    }
    requireWarehouse(companyId, request.warehouseId());
    requireProduct(companyId, request.productId());
    StockBalanceEntity balance = lockBalance(
        companyId,
        request.warehouseId(),
        request.productId());
    balance.addPhysical(quantity);
    guardBalance(balance);
    movements.save(StockMovementEntity.record(
        companyId,
        request.warehouseId(),
        request.productId(),
        MovementType.ADJUSTMENT,
        quantity,
        request.reason().trim(),
        null,
        null));
    return toItem(balance);
  }

  @Override
  @Transactional
  public Reservation reserve(
      UUID companyId,
      UUID warehouseId,
      UUID orderId,
      List<Demand> lines) {
    List<LineResult> results = new ArrayList<>();
    for (Demand demand : lines) {
      BigDecimal needed = DecimalValues.stock(demand.baseQuantity());
      StockBalanceEntity balance = lockBalance(companyId, warehouseId, demand.productId());
      BigDecimal taken = needed.min(balance.available());
      if (taken.signum() < 0) {
        taken = BigDecimal.ZERO.setScale(4);
      }
      if (taken.signum() > 0) {
        balance.reserve(taken);
        movements.save(StockMovementEntity.record(
            companyId,
            warehouseId,
            demand.productId(),
            MovementType.RESERVATION,
            taken,
            null,
            orderId,
            demand.orderLineId()));
      }
      results.add(new LineResult(
          demand.orderLineId(),
          taken,
          needed.subtract(taken)));
    }
    return new Reservation(List.copyOf(results));
  }

  @Override
  @Transactional
  public void release(
      UUID companyId,
      UUID warehouseId,
      UUID orderId,
      List<Held> lines) {
    for (Held held : lines) {
      BigDecimal quantity = DecimalValues.stock(held.reservedBaseQuantity());
      if (quantity.signum() == 0) {
        continue;
      }
      StockBalanceEntity balance = lockBalance(companyId, warehouseId, held.productId());
      balance.release(quantity);
      guardBalance(balance);
      movements.save(StockMovementEntity.record(
          companyId,
          warehouseId,
          held.productId(),
          MovementType.RELEASE,
          quantity,
          null,
          orderId,
          held.orderLineId()));
    }
  }

  @Override
  @Transactional
  public void ship(
      UUID companyId,
      UUID warehouseId,
      UUID orderId,
      UUID deliveryId,
      List<Shipment> lines) {
    for (Shipment shipment : lines) {
      BigDecimal shipped = DecimalValues.stock(shipment.shippedBaseQuantity());
      BigDecimal reserved = DecimalValues.stock(shipment.reservedBaseQuantity());
      if (shipped.signum() <= 0) {
        throw ApiErrors.validation("La quantité livrée doit être positive.");
      }
      if (reserved.signum() < 0 || reserved.compareTo(shipped) > 0) {
        throw ApiErrors.validation("La réservation consommée est invalide.");
      }
      StockBalanceEntity balance = lockBalance(companyId, warehouseId, shipment.productId());
      balance.ship(shipped, reserved);
      guardBalance(balance);
      movements.save(StockMovementEntity.record(
          companyId,
          warehouseId,
          shipment.productId(),
          MovementType.SHIPMENT,
          shipped,
          null,
          orderId,
          shipment.orderLineId(),
          deliveryId));
    }
  }

  private StockBalanceEntity lockBalance(
      UUID companyId,
      UUID warehouseId,
      UUID productId) {
    balances.insertZero(UUID.randomUUID(), companyId, warehouseId, productId);
    return balances.lock(companyId, warehouseId, productId)
        .orElseThrow(ApiErrors::notFound);
  }

  private void requireWarehouse(UUID companyId, UUID warehouseId) {
    if (!warehouses.isActive(companyId, warehouseId)) {
      throw ApiErrors.notFound();
    }
  }

  private void requireProduct(UUID companyId, UUID productId) {
    if (!catalog.productExists(companyId, productId)) {
      throw ApiErrors.notFound();
    }
  }

  private static BigDecimal positive(BigDecimal quantity) {
    BigDecimal scaled = DecimalValues.stock(quantity);
    if (scaled.signum() <= 0) {
      throw ApiErrors.validation("La quantité doit être positive.");
    }
    return scaled;
  }

  private static void guardBalance(StockBalanceEntity balance) {
    if (balance.getPhysicalQty().signum() < 0
        || balance.getReservedQty().signum() < 0
        || balance.getReservedQty().compareTo(balance.getPhysicalQty()) > 0) {
      throw ApiErrors.validation("Le stock disponible deviendrait négatif.");
    }
  }

  private static StockItemResponse toItem(StockBalanceEntity balance) {
    return new StockItemResponse(
        balance.getProductId(),
        DecimalValues.quantityText(balance.getPhysicalQty()),
        DecimalValues.quantityText(balance.getReservedQty()),
        DecimalValues.quantityText(balance.available()));
  }

  private static MovementResponse toMovement(StockMovementEntity movement) {
    return new MovementResponse(
        movement.getId(),
        movement.getWarehouseId(),
        movement.getProductId(),
        movement.getMovementType().name(),
        DecimalValues.quantityText(movement.getQuantity()),
        movement.getReason(),
        movement.getOrderId(),
        movement.getOrderLineId(),
        movement.getDeliveryId(),
        movement.getCreatedAt());
  }
}
