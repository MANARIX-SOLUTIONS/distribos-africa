package com.distribos.delivery.api;

import static com.distribos.delivery.api.DeliveryPayloads.CreateDeliveryRequest;
import static com.distribos.delivery.api.DeliveryPayloads.DeliveryResponse;
import static com.distribos.delivery.api.DeliveryPayloads.DeliveryValidationResult;
import static com.distribos.delivery.api.DeliveryPayloads.UpdateDeliveryRequest;
import static com.distribos.delivery.api.DeliveryPayloads.ValidateDeliveryRequest;
import static com.distribos.delivery.api.DeliveryPayloads.VersionRequest;

import com.distribos.delivery.application.DeliveryService;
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
@RequestMapping("/api/v1/deliveries")
public class DeliveryController {

  private final DeliveryService deliveries;

  public DeliveryController(DeliveryService deliveries) {
    this.deliveries = deliveries;
  }

  @GetMapping
  public PageResponse<DeliveryResponse> list(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "") String q,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) UUID orderId) {
    return deliveries.list(page, size, q, status, orderId);
  }

  @GetMapping("/{deliveryId}")
  public DeliveryResponse get(@PathVariable UUID deliveryId) {
    return deliveries.get(deliveryId);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public DeliveryResponse create(@Valid @RequestBody CreateDeliveryRequest request) {
    return deliveries.create(request);
  }

  @PatchMapping("/{deliveryId}")
  public DeliveryResponse update(
      @PathVariable UUID deliveryId,
      @Valid @RequestBody UpdateDeliveryRequest request) {
    return deliveries.update(deliveryId, request);
  }

  @PostMapping("/{deliveryId}/validate")
  public DeliveryValidationResult validate(
      @PathVariable UUID deliveryId,
      @Valid @RequestBody ValidateDeliveryRequest request) {
    return deliveries.validate(deliveryId, request);
  }

  @PostMapping("/{deliveryId}/cancel")
  public DeliveryResponse cancel(
      @PathVariable UUID deliveryId,
      @RequestBody(required = false) VersionRequest request) {
    return deliveries.cancel(deliveryId, version(request));
  }

  private static Integer version(VersionRequest request) {
    return request == null ? null : request.expectedVersion();
  }
}
