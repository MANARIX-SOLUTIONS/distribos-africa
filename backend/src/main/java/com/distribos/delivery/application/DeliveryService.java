package com.distribos.delivery.application;

import static com.distribos.delivery.api.DeliveryPayloads.CreateDeliveryRequest;
import static com.distribos.delivery.api.DeliveryPayloads.DeliveryLineResponse;
import static com.distribos.delivery.api.DeliveryPayloads.DeliveryResponse;
import static com.distribos.delivery.api.DeliveryPayloads.DeliveryValidationResult;
import static com.distribos.delivery.api.DeliveryPayloads.PlannedLineRequest;
import static com.distribos.delivery.api.DeliveryPayloads.UpdateDeliveryRequest;
import static com.distribos.delivery.api.DeliveryPayloads.ValidateDeliveryRequest;
import static com.distribos.delivery.api.DeliveryPayloads.ValidateLineRequest;

import com.distribos.delivery.domain.DeliveryStatus;
import com.distribos.delivery.infrastructure.DeliveryEntity;
import com.distribos.delivery.infrastructure.DeliveryLineEntity;
import com.distribos.delivery.infrastructure.DeliveryNumberEntity;
import com.distribos.delivery.infrastructure.DeliveryNumberRepository;
import com.distribos.delivery.infrastructure.DeliveryRepository;
import com.distribos.identity.application.CompanyMemberLookup;
import com.distribos.inventory.application.StockReservation;
import com.distribos.inventory.application.StockReservation.Shipment;
import com.distribos.sales.application.OrderFulfillmentPort;
import com.distribos.sales.application.OrderFulfillmentPort.FulfillmentLine;
import com.distribos.sales.application.OrderFulfillmentPort.FulfillmentOrder;
import com.distribos.sales.application.OrderFulfillmentPort.LineShipment;
import com.distribos.shared.api.PageResponse;
import com.distribos.shared.api.Pages;
import com.distribos.shared.exception.ApiErrors;
import com.distribos.shared.persistence.DecimalValues;
import com.distribos.shared.security.AccessGuard;
import com.distribos.shared.security.Permission;
import com.distribos.shared.security.Role;
import com.distribos.shared.tenant.CurrentAccess;
import com.distribos.shared.text.TextValues;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryService {

  private static final ZoneId CLOCK = ZoneId.of("Africa/Dakar");

  private final AccessGuard accessGuard;
  private final DeliveryRepository deliveries;
  private final DeliveryNumberRepository numbers;
  private final OrderFulfillmentPort orders;
  private final StockReservation stock;
  private final CompanyMemberLookup members;
  private final EntityManager entityManager;

  public DeliveryService(
      AccessGuard accessGuard,
      DeliveryRepository deliveries,
      DeliveryNumberRepository numbers,
      OrderFulfillmentPort orders,
      StockReservation stock,
      CompanyMemberLookup members,
      EntityManager entityManager) {
    this.accessGuard = accessGuard;
    this.deliveries = deliveries;
    this.numbers = numbers;
    this.orders = orders;
    this.stock = stock;
    this.members = members;
    this.entityManager = entityManager;
  }

  @Transactional(readOnly = true)
  public PageResponse<DeliveryResponse> list(
      int page,
      int size,
      String query,
      String status,
      UUID orderId) {
    CurrentAccess access = accessGuard.require(Permission.DELIVERIES_READ);
    UUID driverFilter = access.role() == Role.DRIVER ? access.userId() : null;
    Page<DeliveryEntity> result = deliveries.search(
        access.companyId(),
        parseStatus(status),
        orderId,
        driverFilter,
        Pages.term(query),
        Pages.request(page, size));
    return Pages.of(result.map(DeliveryService::toResponse));
  }

  @Transactional(readOnly = true)
  public DeliveryResponse get(UUID deliveryId) {
    CurrentAccess access = accessGuard.require(Permission.DELIVERIES_READ);
    return toResponse(loadVisible(deliveryId, access));
  }

  @Transactional
  public DeliveryResponse create(CreateDeliveryRequest request) {
    CurrentAccess access = accessGuard.require(Permission.DELIVERIES_WRITE);
    UUID companyId = access.companyId();
    FulfillmentOrder order = orders.lockDeliverable(companyId, request.orderId());
    if (request.warehouseId() != null && !request.warehouseId().equals(order.warehouseId())) {
      throw ApiErrors.validation("Le dépôt doit correspondre à celui de la commande.");
    }
    Map<UUID, BigDecimal> held = plannedHold(companyId, order.id(), null);
    DeliveryEntity delivery = DeliveryEntity.draft(
        companyId,
        nextNumber(companyId),
        order.id(),
        order.warehouseId());
    fillLines(delivery, order, request.lines(), held);
    deliveries.save(delivery);
    orders.markPreparing(companyId, order.id());
    return saved(delivery);
  }

  @Transactional
  public DeliveryResponse update(UUID deliveryId, UpdateDeliveryRequest request) {
    CurrentAccess access = accessGuard.require(Permission.DELIVERIES_WRITE);
    DeliveryEntity delivery = loadMutable(deliveryId, access.companyId());
    requireVersion(delivery, request.expectedVersion());
    if (request.assignedDriverUserId() != null) {
      requireDriver(access.companyId(), request.assignedDriverUserId());
      delivery.assignDriver(request.assignedDriverUserId());
    }
    if (request.lines() != null) {
      FulfillmentOrder order = orders.lockDeliverable(
          access.companyId(),
          delivery.getOrderId());
      Map<UUID, BigDecimal> held = plannedHold(
          access.companyId(),
          order.id(),
          delivery.getId());
      delivery.clearLines();
      deliveries.flush();
      fillLines(delivery, order, request.lines(), held);
    }
    return saved(delivery);
  }

  @Transactional
  public DeliveryValidationResult validate(UUID deliveryId, ValidateDeliveryRequest request) {
    CurrentAccess access = accessGuard.require(Permission.DELIVERIES_VALIDATE);
    DeliveryEntity delivery = loadVisible(deliveryId, access);
    if (delivery.getStatus() != DeliveryStatus.DRAFT) {
      throw ApiErrors.conflict("Seule une livraison en brouillon peut être validée.");
    }
    requireVersion(delivery, request.expectedVersion());
    if (access.role() == Role.DRIVER
        && !access.userId().equals(delivery.getAssignedDriverUserId())) {
      throw ApiErrors.forbidden("Cette livraison ne vous est pas assignée.");
    }
    FulfillmentOrder order = orders.lockDeliverable(
        access.companyId(),
        delivery.getOrderId());
    Map<UUID, DeliveryLineEntity> deliveryLines = delivery.getLines().stream()
        .collect(Collectors.toMap(DeliveryLineEntity::getId, Function.identity()));
    Map<UUID, FulfillmentLine> orderLines = order.lines().stream()
        .collect(Collectors.toMap(FulfillmentLine::id, Function.identity()));
    if (request.lines().size() != delivery.getLines().size()) {
      throw ApiErrors.validation("Toutes les lignes de la livraison doivent être confirmées.");
    }
    Set<UUID> seen = new HashSet<>();
    List<Shipment> stockShipments = new ArrayList<>();
    List<LineShipment> orderShipments = new ArrayList<>();
    for (ValidateLineRequest lineRequest : request.lines()) {
      if (!seen.add(lineRequest.deliveryLineId())) {
        throw ApiErrors.validation("Une ligne de livraison est dupliquée.");
      }
      DeliveryLineEntity deliveryLine = deliveryLines.get(lineRequest.deliveryLineId());
      if (deliveryLine == null) {
        throw ApiErrors.validation("Cette ligne de livraison est inconnue.");
      }
      BigDecimal deliveredQty = DecimalValues.quantity(lineRequest.deliveredQuantity());
      if (deliveredQty.compareTo(deliveryLine.getPlannedQuantity()) > 0) {
        throw ApiErrors.validation(
            "La quantité livrée ne peut pas dépasser la quantité préparée.");
      }
      if (deliveredQty.signum() <= 0) {
        throw ApiErrors.validation("La quantité livrée doit être positive.");
      }
      BigDecimal deliveredBase = DecimalValues.baseQuantity(
          deliveredQty,
          deliveryLine.getConversionFactor());
      FulfillmentLine orderLine = orderLines.get(deliveryLine.getOrderLineId());
      if (orderLine == null) {
        throw ApiErrors.validation("Cette ligne de commande est inconnue.");
      }
      if (deliveredBase.compareTo(orderLine.remainingBaseQuantity()) > 0) {
        throw ApiErrors.orderQuantityExceeded();
      }
      BigDecimal reservedConsume = deliveredBase.min(orderLine.reservedBaseQuantity());
      deliveryLine.confirmDelivery(deliveredQty, deliveredBase);
      stockShipments.add(new Shipment(
          orderLine.id(),
          orderLine.productId(),
          deliveredBase,
          reservedConsume));
      orderShipments.add(new LineShipment(
          orderLine.id(),
          deliveredBase,
          reservedConsume));
    }
    stock.ship(
        access.companyId(),
        delivery.getWarehouseId(),
        delivery.getOrderId(),
        delivery.getId(),
        stockShipments);
    orders.applyValidatedShipment(
        access.companyId(),
        delivery.getOrderId(),
        orderShipments);
    String pod = request.proofOfDelivery() == null
        ? null
        : TextValues.optional(request.proofOfDelivery().objectKey());
    delivery.validate(
        Instant.now(),
        request.deliveredAt(),
        TextValues.optional(request.receivedByName()),
        pod);
    entityManager.flush();
    return new DeliveryValidationResult(
        delivery.getId(),
        delivery.getStatus().name(),
        delivery.getValidatedAt(),
        true);
  }

  @Transactional
  public DeliveryResponse cancel(UUID deliveryId, Integer expectedVersion) {
    CurrentAccess access = accessGuard.require(Permission.DELIVERIES_WRITE);
    DeliveryEntity delivery = loadMutable(deliveryId, access.companyId());
    requireVersion(delivery, expectedVersion);
    delivery.cancel(Instant.now());
    entityManager.flush();
    boolean hasOpenDrafts = deliveries.countByCompanyIdAndOrderIdAndStatus(
        access.companyId(),
        delivery.getOrderId(),
        DeliveryStatus.DRAFT) > 0;
    boolean hasValidated = deliveries.countByCompanyIdAndOrderIdAndStatus(
        access.companyId(),
        delivery.getOrderId(),
        DeliveryStatus.VALIDATED) > 0;
    orders.restoreAfterDraftCancelled(
        access.companyId(),
        delivery.getOrderId(),
        hasOpenDrafts,
        hasValidated);
    return saved(delivery);
  }

  private void fillLines(
      DeliveryEntity delivery,
      FulfillmentOrder order,
      List<PlannedLineRequest> requests,
      Map<UUID, BigDecimal> held) {
    Map<UUID, FulfillmentLine> orderLines = order.lines().stream()
        .collect(Collectors.toMap(FulfillmentLine::id, Function.identity()));
    Set<UUID> seen = new HashSet<>();
    int index = 0;
    for (PlannedLineRequest request : requests) {
      if (!seen.add(request.orderLineId())) {
        throw ApiErrors.validation("Une ligne de commande est dupliquée.");
      }
      FulfillmentLine orderLine = orderLines.get(request.orderLineId());
      if (orderLine == null) {
        throw ApiErrors.validation("Cette ligne de commande est inconnue.");
      }
      BigDecimal plannedQty = DecimalValues.quantity(request.plannedQuantity());
      BigDecimal plannedBase = DecimalValues.baseQuantity(
          plannedQty,
          orderLine.conversionFactor());
      BigDecimal available = orderLine.remainingBaseQuantity()
          .subtract(held.getOrDefault(orderLine.id(), BigDecimal.ZERO.setScale(4)));
      if (plannedBase.compareTo(available) > 0) {
        throw ApiErrors.orderQuantityExceeded();
      }
      delivery.addLine(DeliveryLineEntity.plan(
          delivery,
          index,
          orderLine.id(),
          orderLine.productId(),
          orderLine.productUnitId(),
          orderLine.unitCode(),
          plannedQty,
          DecimalValues.stock(orderLine.conversionFactor()),
          plannedBase));
      index++;
    }
  }

  private Map<UUID, BigDecimal> plannedHold(
      UUID companyId,
      UUID orderId,
      UUID excludeDeliveryId) {
    List<DeliveryEntity> drafts = deliveries.findByCompanyIdAndOrderIdAndStatusIn(
        companyId,
        orderId,
        EnumSet.of(DeliveryStatus.DRAFT));
    Map<UUID, BigDecimal> held = new HashMap<>();
    for (DeliveryEntity draft : drafts) {
      if (excludeDeliveryId != null && draft.getId().equals(excludeDeliveryId)) {
        continue;
      }
      for (DeliveryLineEntity line : draft.getLines()) {
        held.merge(
            line.getOrderLineId(),
            line.getPlannedBaseQuantity(),
            BigDecimal::add);
      }
    }
    return held;
  }

  private void requireDriver(UUID companyId, UUID driverUserId) {
    if (!members.isActiveMember(companyId, driverUserId, Role.DRIVER)) {
      throw ApiErrors.validation("Ce livreur n'est pas disponible.");
    }
  }

  private DeliveryEntity loadMutable(UUID deliveryId, UUID companyId) {
    DeliveryEntity delivery = deliveries.findByIdAndCompanyId(deliveryId, companyId)
        .orElseThrow(ApiErrors::notFound);
    if (delivery.getStatus() != DeliveryStatus.DRAFT) {
      throw ApiErrors.conflict("Seule une livraison en brouillon peut être modifiée.");
    }
    return delivery;
  }

  private DeliveryEntity loadVisible(UUID deliveryId, CurrentAccess access) {
    DeliveryEntity delivery = deliveries
        .findByIdAndCompanyId(deliveryId, access.companyId())
        .orElseThrow(ApiErrors::notFound);
    if (access.role() == Role.DRIVER
        && !access.userId().equals(delivery.getAssignedDriverUserId())) {
      throw ApiErrors.notFound();
    }
    return delivery;
  }

  private String nextNumber(UUID companyId) {
    int year = LocalDate.now(CLOCK).getYear();
    numbers.insertZero(UUID.randomUUID(), companyId, year);
    DeliveryNumberEntity sequence = numbers.lock(companyId, year)
        .orElseThrow(ApiErrors::notFound);
    return "LIV-%d-%06d".formatted(year, sequence.next());
  }

  private DeliveryResponse saved(DeliveryEntity delivery) {
    entityManager.flush();
    return toResponse(delivery);
  }

  private static void requireVersion(DeliveryEntity delivery, Integer expectedVersion) {
    if (expectedVersion != null && expectedVersion != delivery.getVersion()) {
      throw ApiErrors.versionConflict();
    }
  }

  private static DeliveryStatus parseStatus(String status) {
    if (status == null || status.isBlank()) {
      return null;
    }
    try {
      return DeliveryStatus.valueOf(status.trim().toUpperCase());
    } catch (IllegalArgumentException exception) {
      throw ApiErrors.validation("Le statut demandé est inconnu.");
    }
  }

  private static DeliveryResponse toResponse(DeliveryEntity delivery) {
    return new DeliveryResponse(
        delivery.getId(),
        delivery.getDeliveryNumber(),
        delivery.getStatus().name(),
        delivery.getOrderId(),
        delivery.getWarehouseId(),
        delivery.getAssignedDriverUserId(),
        delivery.getDeliveredAt(),
        delivery.getReceivedByName(),
        delivery.getPodObjectKey(),
        delivery.getValidatedAt(),
        delivery.getCancelledAt(),
        delivery.getVersion(),
        delivery.getStatus() == DeliveryStatus.VALIDATED,
        delivery.getLines().stream().map(DeliveryService::toLine).toList(),
        delivery.getCreatedAt());
  }

  private static DeliveryLineResponse toLine(DeliveryLineEntity line) {
    return new DeliveryLineResponse(
        line.getId(),
        line.getOrderLineId(),
        line.getProductId(),
        line.getProductUnitId(),
        line.getUnitCode(),
        DecimalValues.quantityText(line.getPlannedQuantity()),
        line.getDeliveredQuantity() == null
            ? null
            : DecimalValues.quantityText(line.getDeliveredQuantity()),
        DecimalValues.quantityText(line.getConversionFactor()),
        DecimalValues.quantityText(line.getPlannedBaseQuantity()),
        line.getDeliveredBaseQuantity() == null
            ? null
            : DecimalValues.quantityText(line.getDeliveredBaseQuantity()));
  }
}
