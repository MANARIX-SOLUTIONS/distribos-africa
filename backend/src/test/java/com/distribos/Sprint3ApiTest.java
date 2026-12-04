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
class Sprint3ApiTest {

  private static final String ADMIN_A = "delivery-admin-a";
  private static final String SALES_A = "delivery-sales-a";
  private static final String WAREHOUSE_A = "delivery-warehouse-a";
  private static final String DRIVER_A = "delivery-driver-a";
  private static final String DRIVER_B = "delivery-driver-b";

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
  private static UUID driverUserId;
  private static String customerA;
  private static String warehouseA;

  @BeforeEach
  void seed() throws Exception {
    if (users.findByOidcSubject(ADMIN_A).isPresent()) {
      return;
    }
    CompanyEntity company = companies.save(CompanyEntity.create(
        "Sahel Livraisons",
        "Sahel Livraisons SARL",
        "Dakar",
        null,
        "delivery@sahel.test"));
    companyA = company.getId();
    bind(ADMIN_A, "delivery-admin-a@test.sn", "Aïcha", company.getId(), Role.ADMIN);
    bind(SALES_A, "delivery-sales-a@test.sn", "Moussa", company.getId(), Role.SALES);
    bind(WAREHOUSE_A, "delivery-warehouse-a@test.sn", "Ibra", company.getId(), Role.WAREHOUSE);
    driverUserId = bind(
        DRIVER_A,
        "delivery-driver-a@test.sn",
        "Omar",
        company.getId(),
        Role.DRIVER);
    bind(
        DRIVER_B,
        "delivery-driver-b@test.sn",
        "Saliou",
        company.getId(),
        Role.DRIVER);
    customerA = id(mockMvc.perform(post("/api/v1/customers")
        .with(token(ADMIN_A, "delivery-admin-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {
              "customerCode": "CLI-LIV",
              "name": "Boutique Médina",
              "customerType": "SHOP",
              "creditLimit": "0.00",
              "paymentTermDays": 0
            }
            """))
        .andExpect(status().isCreated())
        .andReturn());
    warehouseA = id(mockMvc.perform(post("/api/v1/warehouses")
        .with(token(ADMIN_A, "delivery-admin-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"code":"LIV","name":"Dépôt Livraisons"}
            """))
        .andExpect(status().isCreated())
        .andReturn());
  }

  @Test
  void partialDeliveriesKeepReliquatAndUpdateStock() throws Exception {
    ProductRef product = createProduct("RIZ-LIV-" + suffix());
    receive(product.productId(), "100");
    ApprovedOrder order = approvedOrder(product, "20");

    MvcResult firstDraft = mockMvc.perform(post("/api/v1/deliveries")
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(deliveryBody(order.orderId(), order.lineId(), "15")))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("DRAFT"))
        .andExpect(jsonPath("$.deliveryNumber").exists())
        .andReturn();
    JsonNode firstBody = json.readTree(firstDraft.getResponse().getContentAsString());
    String firstId = firstBody.get("id").asText();
    String firstLineId = firstBody.get("lines").get(0).get("id").asText();

    mockMvc.perform(get("/api/v1/orders/" + order.orderId())
        .with(token(ADMIN_A, "delivery-admin-a@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("PREPARING"));

    mockMvc.perform(post("/api/v1/deliveries")
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(deliveryBody(order.orderId(), order.lineId(), "6")))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ORDER_QUANTITY_EXCEEDED"));

    mockMvc.perform(post("/api/v1/deliveries/" + firstId + "/validate")
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(validateBody(firstLineId, "15")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("VALIDATED"))
        .andExpect(jsonPath("$.invoiceEligible").value(true));

    mockMvc.perform(get("/api/v1/orders/" + order.orderId())
        .with(token(ADMIN_A, "delivery-admin-a@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("PARTIALLY_DELIVERED"))
        .andExpect(jsonPath("$.lines[0].deliveredBaseQuantity").value("15.000"))
        .andExpect(jsonPath("$.lines[0].reservedBaseQuantity").value("5.000"));

    mockMvc.perform(get("/api/v1/warehouses/" + warehouseA + "/stock")
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[?(@.productId == '%s')].physical"
            .formatted(product.productId())).value(contains("85.000")))
        .andExpect(jsonPath("$.items[?(@.productId == '%s')].reserved"
            .formatted(product.productId())).value(contains("5.000")))
        .andExpect(jsonPath("$.items[?(@.productId == '%s')].available"
            .formatted(product.productId())).value(contains("80.000")));

    mockMvc.perform(patch("/api/v1/deliveries/" + firstId)
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"assignedDriverUserId":"%s"}
            """.formatted(driverUserId)))
        .andExpect(status().isConflict());

    MvcResult secondDraft = mockMvc.perform(post("/api/v1/deliveries")
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(deliveryBody(order.orderId(), order.lineId(), "5")))
        .andExpect(status().isCreated())
        .andReturn();
    JsonNode secondBody = json.readTree(secondDraft.getResponse().getContentAsString());
    String secondId = secondBody.get("id").asText();
    String secondLineId = secondBody.get("lines").get(0).get("id").asText();

    mockMvc.perform(post("/api/v1/deliveries/" + secondId + "/validate")
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(validateBody(secondLineId, "5")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("VALIDATED"));

    mockMvc.perform(get("/api/v1/orders/" + order.orderId())
        .with(token(ADMIN_A, "delivery-admin-a@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("DELIVERED"))
        .andExpect(jsonPath("$.lines[0].deliveredBaseQuantity").value("20.000"))
        .andExpect(jsonPath("$.lines[0].reservedBaseQuantity").value("0.000"));

    mockMvc.perform(get("/api/v1/warehouses/" + warehouseA + "/stock")
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[?(@.productId == '%s')].physical"
            .formatted(product.productId())).value(contains("80.000")))
        .andExpect(jsonPath("$.items[?(@.productId == '%s')].reserved"
            .formatted(product.productId())).value(contains("0.000")))
        .andExpect(jsonPath("$.items[?(@.productId == '%s')].available"
            .formatted(product.productId())).value(contains("80.000")));
  }

  @Test
  void cancelDraftRestoresReliquatAndDriverScopeIsEnforced() throws Exception {
    ProductRef product = createProduct("HUILE-LIV-" + suffix());
    receive(product.productId(), "50");
    ApprovedOrder order = approvedOrder(product, "20");

    MvcResult draft = mockMvc.perform(post("/api/v1/deliveries")
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(deliveryBody(order.orderId(), order.lineId(), "12")))
        .andExpect(status().isCreated())
        .andReturn();
    JsonNode body = json.readTree(draft.getResponse().getContentAsString());
    String deliveryId = body.get("id").asText();
    int version = body.get("version").asInt();

    mockMvc.perform(patch("/api/v1/deliveries/" + deliveryId)
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {
              "assignedDriverUserId": "%s",
              "expectedVersion": %s
            }
            """.formatted(driverUserId, version)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.assignedDriverUserId").value(driverUserId.toString()));

    mockMvc.perform(get("/api/v1/deliveries/" + deliveryId)
        .with(token(DRIVER_A, "delivery-driver-a@test.sn")))
        .andExpect(status().isOk());

    mockMvc.perform(get("/api/v1/deliveries/" + deliveryId)
        .with(token(DRIVER_B, "delivery-driver-b@test.sn")))
        .andExpect(status().isNotFound());

    mockMvc.perform(get("/api/v1/deliveries")
        .with(token(DRIVER_B, "delivery-driver-b@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[?(@.id == '%s')]".formatted(deliveryId)).isEmpty());

    mockMvc.perform(post("/api/v1/deliveries/" + deliveryId + "/cancel")
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("CANCELLED"));

    mockMvc.perform(get("/api/v1/orders/" + order.orderId())
        .with(token(ADMIN_A, "delivery-admin-a@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("APPROVED"));

    mockMvc.perform(post("/api/v1/deliveries")
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(deliveryBody(order.orderId(), order.lineId(), "20")))
        .andExpect(status().isCreated());
  }

  @Test
  void concurrentValidationsRespectRemainingQuantity() throws Exception {
    ProductRef product = createProduct("SAC-LIV-" + suffix());
    receive(product.productId(), "40");
    ApprovedOrder order = approvedOrder(product, "20");

    String firstId = createDraft(order, "15");
    String secondId = createDraft(order, "5");
    String firstLine = lineId(firstId);
    String secondLine = lineId(secondId);

    ExecutorService pool = Executors.newFixedThreadPool(2);
    CountDownLatch start = new CountDownLatch(1);
    try {
      Future<Integer> left = pool.submit(() -> validateStatus(start, firstId, firstLine, "15"));
      Future<Integer> right = pool.submit(() -> validateStatus(start, secondId, secondLine, "5"));
      start.countDown();
      assertThat(List.of(left.get(20, TimeUnit.SECONDS), right.get(20, TimeUnit.SECONDS)))
          .containsOnly(200);
    } finally {
      pool.shutdownNow();
    }

    mockMvc.perform(get("/api/v1/orders/" + order.orderId())
        .with(token(ADMIN_A, "delivery-admin-a@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("DELIVERED"))
        .andExpect(jsonPath("$.lines[0].deliveredBaseQuantity").value("20.000"));

    MvcResult stock = mockMvc.perform(get("/api/v1/warehouses/" + warehouseA + "/stock")
        .with(token(ADMIN_A, "delivery-admin-a@test.sn")))
        .andExpect(status().isOk())
        .andReturn();
    JsonNode item = findItem(json.readTree(stock.getResponse().getContentAsString()), product.productId());
    assertThat(new BigDecimal(item.get("physical").asText())).isEqualByComparingTo("20");
    assertThat(new BigDecimal(item.get("reserved").asText())).isEqualByComparingTo("0");
  }

  private String createDraft(ApprovedOrder order, String quantity) throws Exception {
    MvcResult result = mockMvc.perform(post("/api/v1/deliveries")
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(deliveryBody(order.orderId(), order.lineId(), quantity)))
        .andExpect(status().isCreated())
        .andReturn();
    return json.readTree(result.getResponse().getContentAsString()).get("id").asText();
  }

  private String lineId(String deliveryId) throws Exception {
    MvcResult result = mockMvc.perform(get("/api/v1/deliveries/" + deliveryId)
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn")))
        .andExpect(status().isOk())
        .andReturn();
    return json.readTree(result.getResponse().getContentAsString())
        .get("lines").get(0).get("id").asText();
  }

  private int validateStatus(
      CountDownLatch start,
      String deliveryId,
      String lineId,
      String quantity) throws Exception {
    start.await(5, TimeUnit.SECONDS);
    return mockMvc.perform(post("/api/v1/deliveries/" + deliveryId + "/validate")
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(validateBody(lineId, quantity)))
        .andReturn()
        .getResponse()
        .getStatus();
  }

  private ApprovedOrder approvedOrder(ProductRef product, String quantity) throws Exception {
    MvcResult created = mockMvc.perform(post("/api/v1/orders")
        .with(token(SALES_A, "delivery-sales-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(orderBody(product, quantity)))
        .andExpect(status().isCreated())
        .andReturn();
    JsonNode body = json.readTree(created.getResponse().getContentAsString());
    String orderId = body.get("id").asText();
    mockMvc.perform(post("/api/v1/orders/" + orderId + "/submit")
        .with(token(SALES_A, "delivery-sales-a@test.sn")))
        .andExpect(status().isOk());
    MvcResult approved = mockMvc.perform(post("/api/v1/orders/" + orderId + "/approve")
        .with(token(WAREHOUSE_A, "delivery-warehouse-a@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("APPROVED"))
        .andReturn();
    String lineId = json.readTree(approved.getResponse().getContentAsString())
        .get("lines").get(0).get("id").asText();
    return new ApprovedOrder(orderId, lineId);
  }

  private void receive(String productId, String quantity) throws Exception {
    mockMvc.perform(post("/api/v1/stock/receipts")
        .with(token(ADMIN_A, "delivery-admin-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"warehouseId":"%s","productId":"%s","quantity":"%s"}
            """.formatted(warehouseA, productId, quantity)))
        .andExpect(status().isCreated());
  }

  private ProductRef createProduct(String sku) throws Exception {
    MvcResult result = mockMvc.perform(post("/api/v1/products")
        .with(token(ADMIN_A, "delivery-admin-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {
              "sku": "%s",
              "name": "Produit livraison",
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

  private String orderBody(ProductRef product, String quantity) {
    return """
        {
          "customerId": "%s",
          "warehouseId": "%s",
          "lines": [
            {
              "productId": "%s",
              "productUnitId": "%s",
              "quantity": "%s"
            }
          ]
        }
        """.formatted(customerA, warehouseA, product.productId(), product.unitId(), quantity);
  }

  private static String deliveryBody(String orderId, String orderLineId, String quantity) {
    return """
        {
          "orderId": "%s",
          "lines": [
            {
              "orderLineId": "%s",
              "plannedQuantity": "%s"
            }
          ]
        }
        """.formatted(orderId, orderLineId, quantity);
  }

  private static String validateBody(String deliveryLineId, String quantity) {
    return """
        {
          "deliveredAt": "2026-12-03T10:15:00Z",
          "receivedByName": "M. Ndiaye",
          "lines": [
            {
              "deliveryLineId": "%s",
              "deliveredQuantity": "%s"
            }
          ]
        }
        """.formatted(deliveryLineId, quantity);
  }

  private static RequestPostProcessor token(String subject, String email) {
    return jwt().jwt(builder -> builder
        .subject(subject)
        .claim("email", email)
        .claim("name", email))
        .authorities(new SimpleGrantedAuthority("ROLE_USER"));
  }

  private UUID bind(String subject, String email, String name, UUID companyId, Role role) {
    UserEntity user = users.save(UserEntity.create(subject, email, name));
    user.activateCompany(companyId);
    memberships.save(MembershipEntity.invite(companyId, email, role, user));
    return user.getId();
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

  private record ApprovedOrder(String orderId, String lineId) {
  }
}
