package com.distribos.sales.application;

import static com.distribos.sales.api.SalesPayloads.LineRequest;
import static com.distribos.sales.api.SalesPayloads.LineResponse;
import static com.distribos.sales.api.SalesPayloads.OrderResponse;
import static com.distribos.sales.api.SalesPayloads.SaveOrderRequest;

import com.distribos.catalog.application.SaleUnitLookup;
import com.distribos.catalog.application.SaleUnitLookup.SaleUnit;
import com.distribos.customer.application.ActiveCustomerLookup;
import com.distribos.identity.application.CompanyProfileLookup;
import com.distribos.inventory.application.StockReservation;
import com.distribos.inventory.application.StockReservation.Demand;
import com.distribos.inventory.application.StockReservation.Held;
import com.distribos.inventory.application.StockReservation.LineResult;
import com.distribos.organization.application.ActiveWarehouseLookup;
import com.distribos.sales.domain.OrderStatus;
import com.distribos.sales.infrastructure.OrderNumberEntity;
import com.distribos.sales.infrastructure.OrderNumberRepository;
import com.distribos.sales.infrastructure.SalesOrderEntity;
import com.distribos.sales.infrastructure.SalesOrderLineEntity;
import com.distribos.sales.infrastructure.SalesOrderRepository;
import com.distribos.shared.api.PageResponse;
import com.distribos.shared.api.Pages;
import com.distribos.shared.exception.ApiErrors;
import com.distribos.shared.persistence.DecimalValues;
import com.distribos.shared.security.AccessGuard;
import com.distribos.shared.security.Permission;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

  private static final ZoneId CLOCK = ZoneId.of("Africa/Dakar");

  private final AccessGuard accessGuard;
  private final SalesOrderRepository orders;
  private final OrderNumberRepository numbers;
  private final ActiveCustomerLookup customers;
  private final ActiveWarehouseLookup warehouses;
  private final SaleUnitLookup catalog;
  private final CompanyProfileLookup companies;
  private final StockReservation stock;
  private final EntityManager entityManager;

  public OrderService(
      AccessGuard accessGuard,
      SalesOrderRepository orders,
      OrderNumberRepository numbers,
      ActiveCustomerLookup customers,
      ActiveWarehouseLookup warehouses,
      SaleUnitLookup catalog,
      CompanyProfileLookup companies,
      StockReservation stock,
      EntityManager entityManager) {
    this.accessGuard = accessGuard;
    this.orders = orders;
    this.numbers = numbers;
    this.customers = customers;
    this.warehouses = warehouses;
    this.catalog = catalog;
    this.companies = companies;
    this.stock = stock;
    this.entityManager = entityManager;
  }

  @Transactional(readOnly = true)
  public PageResponse<OrderResponse> list(int page, int size, String query, String status) {
    UUID companyId = accessGuard.companyId(Permission.ORDERS_READ);
    Page<SalesOrderEntity> result = orders.search(
        companyId,
        parseStatus(status),
        Pages.term(query),
        Pages.request(page, size));
    return Pages.of(result.map(OrderService::toResponse));
  }

  @Transactional(readOnly = true)
  public OrderResponse get(UUID orderId) {
    UUID companyId = accessGuard.companyId(Permission.ORDERS_READ);
    return toResponse(load(orderId, companyId));
  }

  @Transactional
  public OrderResponse create(SaveOrderRequest request) {
    UUID companyId = accessGuard.companyId(Permission.ORDERS_WRITE);
    requireParties(companyId, request.customerId(), request.warehouseId());
    SalesOrderEntity order = SalesOrderEntity.draft(
        companyId,
        nextNumber(companyId),
        request.customerId(),
        request.warehouseId(),
        request.requestedDeliveryDate(),
        currency(companyId));
    fillLines(companyId, order, request.lines());
    orders.save(order);
    return saved(order);
  }

  @Transactional
  public OrderResponse update(UUID orderId, SaveOrderRequest request) {
    UUID companyId = accessGuard.companyId(Permission.ORDERS_WRITE);
    SalesOrderEntity order = load(orderId, companyId);
    requireDraft(order);
    requireVersion(order, request.expectedVersion());
    requireParties(companyId, request.customerId(), request.warehouseId());
    order.replaceHeader(
        request.customerId(),
        request.warehouseId(),
        request.requestedDeliveryDate());
    order.clearLines();
    orders.flush();
    fillLines(companyId, order, request.lines());
    return saved(order);
  }

  @Transactional
  public OrderResponse submit(UUID orderId, Integer expectedVersion) {
    UUID companyId = accessGuard.companyId(Permission.ORDERS_WRITE);
    SalesOrderEntity order = load(orderId, companyId);
    if (order.getStatus() != OrderStatus.DRAFT) {
      throw ApiErrors.conflict("Seule une commande en brouillon peut être soumise.");
    }
    requireVersion(order, expectedVersion);
    order.submit(Instant.now());
    return saved(order);
  }

  @Transactional
  public OrderResponse approve(UUID orderId, Integer expectedVersion) {
    UUID companyId = accessGuard.companyId(Permission.STOCK_RESERVE);
    SalesOrderEntity order = load(orderId, companyId);
    if (order.getStatus() != OrderStatus.SUBMITTED) {
      throw ApiErrors.conflict("Seule une commande soumise peut être confirmée.");
    }
    requireVersion(order, expectedVersion);
    List<Demand> demands = order.getLines().stream()
        .map(line -> new Demand(line.getId(), line.getProductId(), line.getBaseQuantity()))
        .toList();
    Map<UUID, LineResult> reserved = stock.reserve(
        companyId,
        order.getWarehouseId(),
        order.getId(),
        demands)
        .lines()
        .stream()
        .collect(Collectors.toMap(LineResult::orderLineId, Function.identity()));
    for (SalesOrderLineEntity line : order.getLines()) {
      LineResult result = reserved.get(line.getId());
      line.reserve(result.reserved(), result.backordered());
    }
    order.approve(Instant.now());
    return saved(order);
  }

  @Transactional
  public OrderResponse cancel(UUID orderId, Integer expectedVersion) {
    UUID companyId = accessGuard.companyId(Permission.ORDERS_READ);
    SalesOrderEntity order = load(orderId, companyId);
    requireVersion(order, expectedVersion);
    if (order.getStatus() == OrderStatus.APPROVED) {
      accessGuard.companyId(Permission.STOCK_RESERVE);
      List<Held> held = order.getLines().stream()
          .map(line -> new Held(
              line.getId(),
              line.getProductId(),
              line.getReservedBaseQuantity()))
          .toList();
      stock.release(companyId, order.getWarehouseId(), order.getId(), held);
      order.getLines().forEach(SalesOrderLineEntity::clearReservation);
    } else if (order.getStatus() == OrderStatus.DRAFT
        || order.getStatus() == OrderStatus.SUBMITTED) {
      accessGuard.companyId(Permission.ORDERS_WRITE);
    } else {
      throw ApiErrors.conflict("Cette commande ne peut pas être annulée.");
    }
    order.cancel(Instant.now());
    return saved(order);
  }

  private void requireParties(UUID companyId, UUID customerId, UUID warehouseId) {
    if (!customers.isActive(companyId, customerId)) {
      throw ApiErrors.validation("Ce client n'est pas disponible.");
    }
    if (!warehouses.isActive(companyId, warehouseId)) {
      throw ApiErrors.validation("Ce dépôt n'est pas disponible.");
    }
  }

  private void fillLines(
      UUID companyId,
      SalesOrderEntity order,
      List<LineRequest> requests) {
    BigDecimal subtotal = BigDecimal.ZERO.setScale(2);
    BigDecimal discount = BigDecimal.ZERO.setScale(2);
    int index = 0;
    for (LineRequest request : requests) {
      SaleUnit unit = catalog.findUnit(companyId, request.productId(), request.productUnitId())
          .orElseThrow(() -> ApiErrors.validation("Cette unité est inconnue."));
      if (!unit.productActive() || !unit.unitActive()) {
        throw ApiErrors.validation("Cette unité n'est pas active.");
      }
      BigDecimal quantity = DecimalValues.quantity(request.quantity());
      BigDecimal price = DecimalValues.money(
          request.unitPrice() == null ? unit.price() : request.unitPrice());
      BigDecimal lineDiscount = request.discountAmount() == null
          ? BigDecimal.ZERO.setScale(2)
          : DecimalValues.money(request.discountAmount());
      BigDecimal gross = quantity.multiply(price).setScale(2, RoundingMode.HALF_UP);
      if (lineDiscount.compareTo(gross) > 0) {
        throw ApiErrors.validation("La remise dépasse le montant de la ligne.");
      }
      BigDecimal base = DecimalValues.baseQuantity(quantity, unit.factor());
      if (base.signum() <= 0) {
        throw ApiErrors.validation("La quantité convertie doit être positive.");
      }
      order.addLine(SalesOrderLineEntity.create(
          order,
          index,
          request.productId(),
          unit.unitId(),
          unit.code(),
          quantity,
          DecimalValues.stock(unit.factor()),
          base,
          price,
          lineDiscount,
          gross.subtract(lineDiscount)));
      subtotal = subtotal.add(gross);
      discount = discount.add(lineDiscount);
      index++;
    }
    order.applyTotals(subtotal, discount, subtotal.subtract(discount));
  }

  private String nextNumber(UUID companyId) {
    int year = LocalDate.now(CLOCK).getYear();
    numbers.insertZero(UUID.randomUUID(), companyId, year);
    OrderNumberEntity sequence = numbers.lock(companyId, year).orElseThrow(ApiErrors::notFound);
    return "CMD-%d-%06d".formatted(year, sequence.next());
  }

  private OrderResponse saved(SalesOrderEntity order) {
    entityManager.flush();
    return toResponse(order);
  }

  private String currency(UUID companyId) {
    return companies.findById(companyId)
        .orElseThrow(ApiErrors::notFound)
        .currencyCode();
  }

  private SalesOrderEntity load(UUID orderId, UUID companyId) {
    return orders.findByIdAndCompanyId(orderId, companyId).orElseThrow(ApiErrors::notFound);
  }

  private static void requireDraft(SalesOrderEntity order) {
    if (order.getStatus() != OrderStatus.DRAFT) {
      throw ApiErrors.conflict("Seule une commande en brouillon peut être modifiée.");
    }
  }

  private static void requireVersion(SalesOrderEntity order, Integer expectedVersion) {
    if (expectedVersion != null && expectedVersion != order.getVersion()) {
      throw ApiErrors.versionConflict();
    }
  }

  private static OrderStatus parseStatus(String status) {
    if (status == null || status.isBlank()) {
      return null;
    }
    try {
      return OrderStatus.valueOf(status.trim().toUpperCase());
    } catch (IllegalArgumentException exception) {
      throw ApiErrors.validation("Le statut demandé est inconnu.");
    }
  }

  private static OrderResponse toResponse(SalesOrderEntity order) {
    return new OrderResponse(
        order.getId(),
        order.getOrderNumber(),
        order.getStatus().name(),
        order.getCustomerId(),
        order.getWarehouseId(),
        order.getRequestedDeliveryDate(),
        order.getCurrencyCode(),
        DecimalValues.moneyText(order.getSubtotalAmount()),
        DecimalValues.moneyText(order.getDiscountAmount()),
        DecimalValues.moneyText(order.getTotalAmount()),
        order.getVersion(),
        order.getLines().stream().map(OrderService::toLine).toList(),
        order.getCreatedAt(),
        order.getSubmittedAt(),
        order.getApprovedAt(),
        order.getCancelledAt());
  }

  private static LineResponse toLine(SalesOrderLineEntity line) {
    return new LineResponse(
        line.getId(),
        line.getProductId(),
        line.getProductUnitId(),
        line.getUnitCode(),
        DecimalValues.quantityText(line.getQuantity()),
        DecimalValues.quantityText(line.getConversionFactor()),
        DecimalValues.quantityText(line.getBaseQuantity()),
        DecimalValues.quantityText(line.getReservedBaseQuantity()),
        DecimalValues.quantityText(line.getBackorderedBaseQuantity()),
        DecimalValues.quantityText(line.getDeliveredBaseQuantity()),
        DecimalValues.moneyText(line.getUnitPrice()),
        DecimalValues.moneyText(line.getDiscountAmount()),
        DecimalValues.moneyText(line.getLineTotal()));
  }
}
