package com.distribos.catalog.application;

import com.distribos.catalog.api.CatalogPayloads.ProductResponse;
import com.distribos.catalog.api.CatalogPayloads.SaveProductRequest;
import com.distribos.catalog.api.CatalogPayloads.UnitRequest;
import com.distribos.catalog.api.CatalogPayloads.UnitResponse;
import com.distribos.catalog.infrastructure.ProductEntity;
import com.distribos.catalog.infrastructure.ProductRepository;
import com.distribos.catalog.infrastructure.ProductUnitEntity;
import com.distribos.identity.application.CompanyProfileLookup;
import com.distribos.shared.api.PageResponse;
import com.distribos.shared.api.Pages;
import com.distribos.shared.exception.ApiErrors;
import com.distribos.shared.persistence.DecimalValues;
import com.distribos.shared.security.AccessGuard;
import com.distribos.shared.security.Permission;
import com.distribos.shared.text.TextValues;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

  private static final BigDecimal ONE = new BigDecimal("1.000");

  private final AccessGuard accessGuard;
  private final ProductRepository products;
  private final CompanyProfileLookup companies;

  public ProductService(
      AccessGuard accessGuard,
      ProductRepository products,
      CompanyProfileLookup companies) {
    this.accessGuard = accessGuard;
    this.products = products;
    this.companies = companies;
  }

  @Transactional(readOnly = true)
  public PageResponse<ProductResponse> list(int page, int size, String query) {
    UUID companyId = accessGuard.companyId(Permission.CATALOG_READ);
    Page<ProductEntity> result = products.search(
        companyId,
        Pages.term(query),
        Pages.request(page, size));
    return Pages.of(result.map(ProductService::toResponse));
  }

  @Transactional(readOnly = true)
  public ProductResponse get(UUID productId) {
    UUID companyId = accessGuard.companyId(Permission.CATALOG_READ);
    return toResponse(load(productId, companyId));
  }

  @Transactional
  public ProductResponse create(SaveProductRequest request) {
    UUID companyId = accessGuard.companyId(Permission.CATALOG_WRITE);
    String sku = TextValues.code(request.sku());
    if (products.existsByCompanyIdAndSku(companyId, sku)) {
      throw ApiErrors.conflict("Cette référence produit existe déjà.");
    }
    BigDecimal price = DecimalValues.money(request.salePrice());
    List<NormalizedUnit> units = normalize(request.units(), request.baseUnit(), price);
    String currency = companies.findById(companyId)
        .orElseThrow(ApiErrors::notFound)
        .currencyCode();
    ProductEntity product = ProductEntity.create(
        companyId,
        sku,
        request.name().trim(),
        TextValues.optional(request.description()),
        TextValues.optional(request.category()),
        price,
        currency,
        DecimalValues.quantity(request.stockAlertThreshold()));
    applyUnits(product, units);
    return toResponse(products.save(product));
  }

  @Transactional
  public ProductResponse update(UUID productId, SaveProductRequest request) {
    UUID companyId = accessGuard.companyId(Permission.CATALOG_WRITE);
    ProductEntity product = load(productId, companyId);
    String sku = TextValues.code(request.sku());
    if (!product.getSku().equals(sku) && products.existsByCompanyIdAndSku(companyId, sku)) {
      throw ApiErrors.conflict("Cette référence produit existe déjà.");
    }
    BigDecimal price = DecimalValues.money(request.salePrice());
    boolean active = request.isActive() == null || request.isActive();
    product.update(
        sku,
        request.name().trim(),
        TextValues.optional(request.description()),
        TextValues.optional(request.category()),
        price,
        DecimalValues.quantity(request.stockAlertThreshold()),
        active);
    if (request.units() != null) {
      List<NormalizedUnit> units = normalize(request.units(), request.baseUnit(), price);
      product.clearUnits();
      products.flush();
      applyUnits(product, units);
    } else if (request.baseUnit() != null
        && !request.baseUnit().isBlank()
        && !TextValues.code(request.baseUnit()).equals(product.getBaseUnit())) {
      throw ApiErrors.validation(
          "L'unité de base doit correspondre à l'unité marquée comme base.");
    }
    return toResponse(product);
  }

  private ProductEntity load(UUID productId, UUID companyId) {
    return products.findByIdAndCompanyId(productId, companyId)
        .orElseThrow(ApiErrors::notFound);
  }

  private void applyUnits(ProductEntity product, List<NormalizedUnit> units) {
    String baseCode = units.stream()
        .filter(NormalizedUnit::base)
        .map(NormalizedUnit::code)
        .findFirst()
        .orElseThrow(() -> ApiErrors.validation("Un produit doit avoir une unité de base."));
    product.assignBaseUnit(baseCode);
    for (NormalizedUnit unit : units) {
      product.addUnit(ProductUnitEntity.create(
          product,
          unit.code(),
          unit.name(),
          unit.factor(),
          unit.base(),
          unit.price()));
    }
  }

  private List<NormalizedUnit> normalize(
      List<UnitRequest> requested,
      String baseUnit,
      BigDecimal productPrice) {
    if (requested == null || requested.isEmpty()) {
      if (baseUnit == null || baseUnit.isBlank()) {
        throw ApiErrors.validation("L'unité de base est obligatoire.");
      }
      String code = TextValues.code(baseUnit);
      return List.of(new NormalizedUnit(code, code, ONE, true, productPrice));
    }
    Set<String> codes = new HashSet<>();
    int baseCount = 0;
    String baseCode = null;
    List<NormalizedUnit> units = new java.util.ArrayList<>();
    for (UnitRequest unit : requested) {
      String code = TextValues.code(unit.code());
      if (!codes.add(code)) {
        throw ApiErrors.validation("Les codes d'unité doivent être uniques.");
      }
      BigDecimal factor = DecimalValues.quantity(unit.conversionFactor());
      if (unit.base()) {
        baseCount++;
        baseCode = code;
        if (factor.compareTo(ONE) != 0) {
          throw ApiErrors.validation(
              "Le facteur de l'unité de base doit être égal à 1.");
        }
      }
      BigDecimal price = unit.salePrice() == null
          ? productPrice
          : DecimalValues.money(unit.salePrice());
      units.add(new NormalizedUnit(code, unit.name().trim(), factor, unit.base(), price));
    }
    if (baseCount != 1) {
      throw ApiErrors.validation("Un produit doit avoir exactement une unité de base.");
    }
    if (baseUnit != null
        && !baseUnit.isBlank()
        && !TextValues.code(baseUnit).equals(baseCode)) {
      throw ApiErrors.validation(
          "L'unité de base doit correspondre à l'unité marquée comme base.");
    }
    return List.copyOf(units);
  }

  private static ProductResponse toResponse(ProductEntity product) {
    return new ProductResponse(
        product.getId(),
        product.getSku(),
        product.getName(),
        product.getDescription(),
        product.getCategory(),
        product.getBaseUnit(),
        DecimalValues.moneyText(product.getSalePrice()),
        product.getCurrencyCode(),
        DecimalValues.quantityText(product.getStockAlertThreshold()),
        product.isActive(),
        product.getUnits().stream().map(ProductService::toUnit).toList(),
        product.getCreatedAt());
  }

  private static UnitResponse toUnit(ProductUnitEntity unit) {
    return new UnitResponse(
        unit.getId(),
        unit.getCode(),
        unit.getName(),
        DecimalValues.quantityText(unit.getConversionFactor()),
        unit.isBase(),
        unit.getSalePrice() == null ? null : DecimalValues.moneyText(unit.getSalePrice()),
        unit.isActive());
  }

  private record NormalizedUnit(
      String code,
      String name,
      BigDecimal factor,
      boolean base,
      BigDecimal price) {
  }
}
