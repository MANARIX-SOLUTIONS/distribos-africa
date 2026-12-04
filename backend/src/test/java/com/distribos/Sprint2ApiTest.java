package com.distribos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.distribos.identity.infrastructure.MembershipEntity;
import com.distribos.identity.infrastructure.MembershipRepository;
import com.distribos.identity.infrastructure.UserEntity;
import com.distribos.identity.infrastructure.UserRepository;
import com.distribos.organization.infrastructure.CompanyEntity;
import com.distribos.organization.infrastructure.CompanyRepository;
import com.distribos.shared.security.Role;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestcontainersConfiguration.class)
class Sprint2ApiTest {

  private static final String ADMIN_A = "orders-admin-a";
  private static final String SALES_A = "orders-sales-a";
  private static final String WAREHOUSE_A = "orders-warehouse-a";
  private static final String ADMIN_B = "orders-admin-b";

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper json;

  @Autowired
  private CompanyRepository companies;

  @Autowired
  private UserRepository users;

  @Autowired
  private MembershipRepository memberships;

  private static UUID companyA;
  private static String customerA;
  private static String warehouseA;

  @BeforeEach
  void seed() throws Exception {
    if (users.findByOidcSubject(ADMIN_A).isPresent()) {
      return;
    }
    CompanyEntity first = companies.save(CompanyEntity.create(
        "Sahel Commandes",
        "Sahel Commandes SARL",
        "Dakar",
        null,
        "orders@sahel.test"));
    CompanyEntity second = companies.save(CompanyEntity.create(
        "Teranga Commandes",
        "Teranga Commandes SUARL",
        "Thiès",
        null,
        "orders@teranga.test"));
    companyA = first.getId();
    bind(ADMIN_A, "orders-admin-a@test.sn", "Aïcha", first.getId(), Role.ADMIN);
    bind(SALES_A, "orders-sales-a@test.sn", "Moussa", first.getId(), Role.SALES);
    bind(WAREHOUSE_A, "orders-warehouse-a@test.sn", "Ibra", first.getId(), Role.WAREHOUSE);
    bind(ADMIN_B, "orders-admin-b@test.sn", "Fatou", second.getId(), Role.ADMIN);
    customerA = id(mockMvc.perform(post("/api/v1/customers")
        .with(token(ADMIN_A, "orders-admin-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {
              "customerCode": "CLI-CMD",
              "name": "Boutique Plateau",
              "customerType": "SHOP",
              "creditLimit": "0.00",
              "paymentTermDays": 0
            }
            """))
        .andExpect(status().isCreated())
        .andReturn());
    warehouseA = id(mockMvc.perform(post("/api/v1/warehouses")
        .with(token(ADMIN_A, "orders-admin-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"code":"DKR","name":"Dépôt Dakar"}
            """))
        .andExpect(status().isCreated())
        .andReturn());
  }

  @Test
  void confirmationReservesStockAndCancelReleasesIt() throws Exception {
    ProductRef product = createProduct("RIZ-" + suffix());
    receive(product.productId(), "100");

    mockMvc.perform(post("/api/v1/orders")
        .with(token(WAREHOUSE_A, "orders-warehouse-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(orderBody(product, "20", null)))
        .andExpect(status().isForbidden());

    MvcResult created = mockMvc.perform(post("/api/v1/orders")
        .with(token(SALES_A, "orders-sales-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(orderBody(product, "20", "1.00")))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("DRAFT"))
        .andExpect(jsonPath("$.orderNumber").exists())
        .andExpect(jsonPath("$.totalAmount").value("200000.00"))
        .andExpect(jsonPath("$.lines[0].lineTotal").value("200000.00"))
        .andReturn();
    String orderId = json.readTree(created.getResponse().getContentAsString()).get("id").asText();

    mockMvc.perform(post("/api/v1/orders/" + orderId + "/approve")
        .with(token(SALES_A, "orders-sales-a@test.sn")))
        .andExpect(status().isForbidden());

    MvcResult submitted = mockMvc.perform(post("/api/v1/orders/" + orderId + "/submit")
        .with(token(SALES_A, "orders-sales-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            { "expectedVersion": %s }
            """.formatted(json.readTree(created.getResponse().getContentAsString()).get("version").asInt())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("SUBMITTED"))
        .andReturn();

    mockMvc.perform(post("/api/v1/orders/" + orderId + "/approve")
        .with(token(WAREHOUSE_A, "orders-warehouse-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            { "expectedVersion": %s }
            """.formatted(json.readTree(submitted.getResponse().getContentAsString()).get("version").asInt())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("APPROVED"))
        .andExpect(jsonPath("$.lines[0].reservedBaseQuantity").value("20.000"))
        .andExpect(jsonPath("$.lines[0].backorderedBaseQuantity").value("0.000"));

    mockMvc.perform(get("/api/v1/warehouses/" + warehouseA + "/stock")
        .with(token(SALES_A, "orders-sales-a@test.sn")))
        .andExpect(status().isForbidden());

    mockMvc.perform(get("/api/v1/warehouses/" + warehouseA + "/stock")
        .with(token(WAREHOUSE_A, "orders-warehouse-a@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[?(@.productId == '%s')].reserved"
            .formatted(product.productId())).value(contains("20.000")))
        .andExpect(jsonPath("$.items[?(@.productId == '%s')].available"
            .formatted(product.productId())).value(contains("80.000")));

    mockMvc.perform(get("/api/v1/orders").with(token(ADMIN_B, "orders-admin-b@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[?(@.id == '%s')]".formatted(orderId)).isEmpty());
    mockMvc.perform(get("/api/v1/orders/" + orderId).with(token(ADMIN_B, "orders-admin-b@test.sn")))
        .andExpect(status().isNotFound());
    mockMvc.perform(get("/api/v1/warehouses/" + warehouseA + "/stock")
        .with(token(ADMIN_B, "orders-admin-b@test.sn")))
        .andExpect(status().isNotFound());

    mockMvc.perform(post("/api/v1/orders/" + orderId + "/cancel")
        .with(token(WAREHOUSE_A, "orders-warehouse-a@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("CANCELLED"));

    mockMvc.perform(get("/api/v1/warehouses/" + warehouseA + "/stock")
        .with(token(WAREHOUSE_A, "orders-warehouse-a@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[?(@.productId == '%s')].available"
            .formatted(product.productId())).value(contains("100.000")))
        .andExpect(jsonPath("$.items[?(@.productId == '%s')].reserved"
            .formatted(product.productId())).value(contains("0.000")));
  }

  @Test
  void unknownOrInactiveUnitIsRejected() throws Exception {
    String sku = "HUILE-" + suffix();
    ProductRef product = createProduct(sku);
    mockMvc.perform(post("/api/v1/orders")
        .with(token(SALES_A, "orders-sales-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(orderBody(new ProductRef(product.productId(), UUID.randomUUID().toString()), "1", null)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

    mockMvc.perform(patch("/api/v1/products/" + product.productId())
        .with(token(ADMIN_A, "orders-admin-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {
              "sku": "%s",
              "name": "Huile",
              "salePrice": "10000.00",
              "stockAlertThreshold": "0",
              "isActive": false
            }
            """.formatted(sku)))
        .andExpect(status().isOk());

    mockMvc.perform(post("/api/v1/orders")
        .with(token(SALES_A, "orders-sales-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(orderBody(product, "1", null)))
        .andExpect(status().isBadRequest());
  }

  @Test
  void concurrentApprovalsNeverMakeStockAvailableNegative() throws Exception {
    ProductRef product = createProduct("SAC-" + suffix());
    receive(product.productId(), "30");
    String first = submittedOrder(product, "20");
    String second = submittedOrder(product, "20");
    ExecutorService pool = Executors.newFixedThreadPool(2);
    CountDownLatch start = new CountDownLatch(1);
    try {
      Future<Integer> left = pool.submit(() -> approveStatus(start, first));
      Future<Integer> right = pool.submit(() -> approveStatus(start, second));
      start.countDown();
      assertThat(List.of(left.get(20, TimeUnit.SECONDS), right.get(20, TimeUnit.SECONDS)))
          .containsOnly(200);
    } finally {
      pool.shutdownNow();
    }

    MvcResult stock = mockMvc.perform(get("/api/v1/warehouses/" + warehouseA + "/stock")
        .with(token(ADMIN_A, "orders-admin-a@test.sn")))
        .andExpect(status().isOk())
        .andReturn();
    JsonNode item = findItem(json.readTree(stock.getResponse().getContentAsString()), product.productId());
    assertThat(new BigDecimal(item.get("available").asText())).isEqualByComparingTo("0");
    assertThat(new BigDecimal(item.get("reserved").asText())).isEqualByComparingTo("30");
    assertThat(item.get("available").asText()).doesNotStartWith("-");

    BigDecimal backordered = backordered(first).add(backordered(second));
    assertThat(backordered).isEqualByComparingTo("10");
  }

  private String submittedOrder(ProductRef product, String quantity) throws Exception {
    MvcResult created = mockMvc.perform(post("/api/v1/orders")
        .with(token(SALES_A, "orders-sales-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(orderBody(product, quantity, null)))
        .andExpect(status().isCreated())
        .andReturn();
    String orderId = json.readTree(created.getResponse().getContentAsString()).get("id").asText();
    mockMvc.perform(post("/api/v1/orders/" + orderId + "/submit")
        .with(token(SALES_A, "orders-sales-a@test.sn")))
        .andExpect(status().isOk());
    return orderId;
  }

  private int approveStatus(CountDownLatch start, String orderId) throws Exception {
    start.await(5, TimeUnit.SECONDS);
    return mockMvc.perform(post("/api/v1/orders/" + orderId + "/approve")
        .with(token(WAREHOUSE_A, "orders-warehouse-a@test.sn")))
        .andReturn()
        .getResponse()
        .getStatus();
  }

  private BigDecimal backordered(String orderId) throws Exception {
    MvcResult result = mockMvc.perform(get("/api/v1/orders/" + orderId)
        .with(token(ADMIN_A, "orders-admin-a@test.sn")))
        .andExpect(status().isOk())
        .andReturn();
    return new BigDecimal(json.readTree(result.getResponse().getContentAsString())
        .get("lines").get(0).get("backorderedBaseQuantity").asText());
  }

  private void receive(String productId, String quantity) throws Exception {
    mockMvc.perform(post("/api/v1/stock/receipts")
        .with(token(ADMIN_A, "orders-admin-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"warehouseId":"%s","productId":"%s","quantity":"%s"}
            """.formatted(warehouseA, productId, quantity)))
        .andExpect(status().isCreated());
  }

  private ProductRef createProduct(String sku) throws Exception {
    MvcResult result = mockMvc.perform(post("/api/v1/products")
        .with(token(ADMIN_A, "orders-admin-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {
              "sku": "%s",
              "name": "Produit test",
              "baseUnit": "KG",
              "salePrice": "10000.00",
              "stockAlertThreshold": "0",
              "units": [
                {
                  "code": "KG",
                  "name": "Kilogramme",
                  "conversionFactor": "1",
                  "isBase": true
                }
              ]
            }
            """.formatted(sku)))
        .andExpect(status().isCreated())
        .andReturn();
    JsonNode body = json.readTree(result.getResponse().getContentAsString());
    return new ProductRef(body.get("id").asText(), body.get("units").get(0).get("id").asText());
  }

  private String orderBody(ProductRef product, String quantity, String ignoredTotal) {
    String extra = ignoredTotal == null ? "" : ",\"totalAmount\":\"" + ignoredTotal + "\"";
    return """
        {
          "customerId": "%s",
          "warehouseId": "%s",
          "lines": [
            {
              "productId": "%s",
              "productUnitId": "%s",
              "quantity": "%s",
              "lineTotal": "1.00"
            }
          ]
          %s
        }
        """.formatted(
        customerA,
        warehouseA,
        product.productId(),
        product.unitId(),
        quantity,
        extra);
  }

  private static RequestPostProcessor token(String subject, String email) {
    return jwt().jwt(builder -> builder
        .subject(subject)
        .claim("email", email)
        .claim("name", email))
        .authorities(new SimpleGrantedAuthority("ROLE_USER"));
  }

  private void bind(String subject, String email, String name, UUID companyId, Role role) {
    UserEntity user = users.save(UserEntity.create(subject, email, name));
    user.activateCompany(companyId);
    memberships.save(MembershipEntity.invite(companyId, email, role, user));
  }

  private static String id(MvcResult result) throws Exception {
    return new ObjectMapper().readTree(result.getResponse().getContentAsString()).get("id").asText();
  }

  private static JsonNode findItem(JsonNode page, String productId) {
    for (JsonNode item : page.get("items")) {
      if (productId.equals(item.get("productId").asText())) {
        return item;
      }
    }
    throw new AssertionError("Stock introuvable pour " + productId);
  }

  private static String suffix() {
    return UUID.randomUUID().toString().substring(0, 8);
  }

  private record ProductRef(String productId, String unitId) {
  }
}
