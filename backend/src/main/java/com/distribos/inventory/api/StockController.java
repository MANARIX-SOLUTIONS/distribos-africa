package com.distribos.inventory.api;

import static com.distribos.inventory.api.InventoryPayloads.AdjustmentRequest;
import static com.distribos.inventory.api.InventoryPayloads.MovementResponse;
import static com.distribos.inventory.api.InventoryPayloads.ReceiptRequest;
import static com.distribos.inventory.api.InventoryPayloads.StockItemResponse;

import com.distribos.inventory.application.StockService;
import com.distribos.shared.api.PageResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StockController {

  private final StockService stock;

  public StockController(StockService stock) {
    this.stock = stock;
  }

  @GetMapping("/api/v1/warehouses/{warehouseId}/stock")
  public PageResponse<StockItemResponse> list(
      @PathVariable UUID warehouseId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return stock.list(warehouseId, page, size);
  }

  @GetMapping("/api/v1/stock/movements")
  public PageResponse<MovementResponse> movements(
      @RequestParam(required = false) UUID warehouseId,
      @RequestParam(required = false) UUID productId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return stock.movements(warehouseId, productId, page, size);
  }

  @PostMapping("/api/v1/stock/receipts")
  @ResponseStatus(HttpStatus.CREATED)
  public StockItemResponse receive(@Valid @RequestBody ReceiptRequest request) {
    return stock.receive(request);
  }

  @PostMapping("/api/v1/stock/adjustments")
  public StockItemResponse adjust(@Valid @RequestBody AdjustmentRequest request) {
    return stock.adjust(request);
  }
}
