package com.distribos.customer.api;

import com.distribos.customer.api.CustomerPayloads.CustomerResponse;
import com.distribos.customer.api.CustomerPayloads.SaveCustomerRequest;
import com.distribos.customer.application.CustomerService;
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
@RequestMapping("/api/v1/customers")
public class CustomerController {

  private final CustomerService customers;

  public CustomerController(CustomerService customers) {
    this.customers = customers;
  }

  @GetMapping
  public PageResponse<CustomerResponse> list(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "") String q) {
    return customers.list(page, size, q);
  }

  @GetMapping("/{customerId}")
  public CustomerResponse get(@PathVariable UUID customerId) {
    return customers.get(customerId);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public CustomerResponse create(@Valid @RequestBody SaveCustomerRequest request) {
    return customers.create(request);
  }

  @PatchMapping("/{customerId}")
  public CustomerResponse update(
      @PathVariable UUID customerId,
      @Valid @RequestBody SaveCustomerRequest request) {
    return customers.update(customerId, request);
  }
}
