package com.distribos.catalog.api;

import com.distribos.catalog.api.CatalogPayloads.ProductResponse;
import com.distribos.catalog.api.CatalogPayloads.SaveProductRequest;
import com.distribos.catalog.application.ProductService;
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
@RequestMapping("/api/v1/products")
public class ProductController {

  private final ProductService products;

  public ProductController(ProductService products) {
    this.products = products;
  }

  @GetMapping
  public PageResponse<ProductResponse> list(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "") String q) {
    return products.list(page, size, q);
  }

  @GetMapping("/{productId}")
  public ProductResponse get(@PathVariable UUID productId) {
    return products.get(productId);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ProductResponse create(@Valid @RequestBody SaveProductRequest request) {
    return products.create(request);
  }

  @PatchMapping("/{productId}")
  public ProductResponse update(
      @PathVariable UUID productId,
      @Valid @RequestBody SaveProductRequest request) {
    return products.update(productId, request);
  }
}
