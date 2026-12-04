package com.distribos.sales.api;

import static com.distribos.sales.api.SalesPayloads.OrderResponse;
import static com.distribos.sales.api.SalesPayloads.SaveOrderRequest;
import static com.distribos.sales.api.SalesPayloads.VersionRequest;

import com.distribos.sales.application.OrderService;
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
@RequestMapping("/api/v1/orders")
public class OrderController {

  private final OrderService orders;

  public OrderController(OrderService orders) {
    this.orders = orders;
  }

  @GetMapping
  public PageResponse<OrderResponse> list(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "") String q,
      @RequestParam(required = false) String status) {
    return orders.list(page, size, q, status);
  }

  @GetMapping("/{orderId}")
  public OrderResponse get(@PathVariable UUID orderId) {
    return orders.get(orderId);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public OrderResponse create(@Valid @RequestBody SaveOrderRequest request) {
    return orders.create(request);
  }

  @PatchMapping("/{orderId}")
  public OrderResponse update(
      @PathVariable UUID orderId,
      @Valid @RequestBody SaveOrderRequest request) {
    return orders.update(orderId, request);
  }

  @PostMapping("/{orderId}/submit")
  public OrderResponse submit(
      @PathVariable UUID orderId,
      @RequestBody(required = false) VersionRequest request) {
    return orders.submit(orderId, version(request));
  }

  @PostMapping("/{orderId}/approve")
  public OrderResponse approve(
      @PathVariable UUID orderId,
      @RequestBody(required = false) VersionRequest request) {
    return orders.approve(orderId, version(request));
  }

  @PostMapping("/{orderId}/cancel")
  public OrderResponse cancel(
      @PathVariable UUID orderId,
      @RequestBody(required = false) VersionRequest request) {
    return orders.cancel(orderId, version(request));
  }

  private static Integer version(VersionRequest request) {
    return request == null ? null : request.expectedVersion();
  }
}
