package com.distribos;

import static org.assertj.core.api.Assertions.assertThat;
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
import com.fasterxml.jackson.databind.ObjectMapper;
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
class Sprint1ApiTest {

  private static final String ADMIN_A = "admin-a";
  private static final String SALES_A = "sales-a";
  private static final String ADMIN_B = "admin-b";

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
  private static UUID companyB;

  @BeforeEach
  void seed() {
    if (users.findByOidcSubject(ADMIN_A).isPresent()) {
      companyA = users.findByOidcSubject(ADMIN_A).orElseThrow().getActiveCompanyId();
      companyB = users.findByOidcSubject(ADMIN_B).orElseThrow().getActiveCompanyId();
      return;
    }
    CompanyEntity first = companies.save(CompanyEntity.create(
        "Sahel Distribution",
        "Sahel Distribution SARL",
        "Dakar",
        null,
        "contact@sahel.test"));
    CompanyEntity second = companies.save(CompanyEntity.create(
        "Teranga Grossiste",
        "Teranga Grossiste SUARL",
        "Thiès",
        null,
        "contact@teranga.test"));
    companyA = first.getId();
    companyB = second.getId();
    bind(ADMIN_A, "admin-a@test.sn", "Aïcha Ndiaye", companyA, Role.ADMIN);
    bind(SALES_A, "sales-a@test.sn", "Moussa Diallo", companyA, Role.SALES);
    bind(ADMIN_B, "admin-b@test.sn", "Fatou Sarr", companyB, Role.ADMIN);
  }

  @Test
  void missingOrInvalidTokenIsRejected() throws Exception {
    mockMvc.perform(get("/api/v1/customers"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));

    mockMvc.perform(get("/api/v1/customers")
        .header("Authorization", "Bearer not-a-jwt"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
  }

  @Test
  void unknownAccountIsForbidden() throws Exception {
    mockMvc.perform(get("/api/v1/me").with(token("stranger", "stranger@test.sn")))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void firstLoginBindsTheInvitedEmail() throws Exception {
    memberships.save(MembershipEntity.invite(
        companyA,
        "pending@test.sn",
        Role.WAREHOUSE,
        null));

    mockMvc.perform(get("/api/v1/me").with(token("pending-sub", "pending@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value("pending@test.sn"))
        .andExpect(jsonPath("$.activeCompany.id").value(companyA.toString()))
        .andExpect(jsonPath("$.role").value("WAREHOUSE"));

    assertThat(users.findByOidcSubject("pending-sub")).isPresent();
  }

  @Test
  void concurrentFirstLoginBindsTheSameAccount() throws Exception {
    String email = "race-" + UUID.randomUUID() + "@test.sn";
    memberships.save(MembershipEntity.invite(
        companyA,
        email,
        Role.DRIVER,
        null));
    ExecutorService pool = Executors.newFixedThreadPool(2);
    CountDownLatch start = new CountDownLatch(1);
    try {
      Future<Integer> first = pool.submit(() -> statusAfter(start, "race-sub", email));
      Future<Integer> second = pool.submit(() -> statusAfter(start, "race-sub", email));
      start.countDown();
      assertThat(List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)))
          .containsOnly(200);
    } finally {
      pool.shutdownNow();
    }
    assertThat(users.findByOidcSubject("race-sub")).isPresent();
  }

  @Test
  void permissionsValidationPackagingAndTenantIsolation() throws Exception {
    mockMvc.perform(patch("/api/v1/company")
        .with(token(SALES_A, "sales-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(companyBody("Nom interdit")))
        .andExpect(status().isForbidden());

    mockMvc.perform(post("/api/v1/users")
        .with(token(SALES_A, "sales-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"email":"nouveau@test.sn","role":"SALES"}
            """))
        .andExpect(status().isForbidden());

    mockMvc.perform(post("/api/v1/products")
        .with(token(SALES_A, "sales-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(productBody("RIZ-SALES", false)))
        .andExpect(status().isForbidden());

    String customerCode = "CLI-" + UUID.randomUUID().toString().substring(0, 8);
    MvcResult created = mockMvc.perform(post("/api/v1/customers")
        .with(token(ADMIN_A, "admin-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(customerBody(customerCode)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.customerCode").value(customerCode.toUpperCase()))
        .andExpect(jsonPath("$.creditLimit").value("500000.00"))
        .andReturn();
    String customerId = json.readTree(created.getResponse().getContentAsString()).get("id").asText();

    mockMvc.perform(post("/api/v1/customers")
        .with(token(ADMIN_A, "admin-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(customerBody(customerCode)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("CONFLICT"));

    mockMvc.perform(post("/api/v1/products")
        .with(token(ADMIN_A, "admin-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(productBody("RIZ-" + UUID.randomUUID().toString().substring(0, 8), true)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

    MvcResult product = mockMvc.perform(post("/api/v1/products")
        .with(token(ADMIN_A, "admin-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(productBody("RIZ-" + UUID.randomUUID().toString().substring(0, 8), false)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.currencyCode").value("XOF"))
        .andExpect(jsonPath("$.units.length()").value(2))
        .andExpect(jsonPath("$.units[?(@.isBase == true)].code").value("KG"))
        .andReturn();
    String productId = json.readTree(product.getResponse().getContentAsString()).get("id").asText();

    MvcResult warehouse = mockMvc.perform(post("/api/v1/warehouses")
        .with(token(ADMIN_A, "admin-a@test.sn"))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"code":"DKR-%s","name":"Dépôt Dakar","address":"Dakar"}
            """.formatted(UUID.randomUUID().toString().substring(0, 4))))
        .andExpect(status().isCreated())
        .andReturn();
    String warehouseId = json.readTree(warehouse.getResponse().getContentAsString())
        .get("id")
        .asText();

    mockMvc.perform(get("/api/v1/customers").with(token(ADMIN_B, "admin-b@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[?(@.id == '%s')]".formatted(customerId)).isEmpty());

    mockMvc.perform(get("/api/v1/customers/" + customerId).with(token(ADMIN_B, "admin-b@test.sn")))
        .andExpect(status().isNotFound());

    mockMvc.perform(get("/api/v1/products/" + productId).with(token(ADMIN_B, "admin-b@test.sn")))
        .andExpect(status().isNotFound());

    mockMvc.perform(get("/api/v1/warehouses/" + warehouseId)
        .with(token(ADMIN_B, "admin-b@test.sn")))
        .andExpect(status().isNotFound());

    mockMvc.perform(get("/api/v1/customers/" + customerId).with(token(ADMIN_A, "admin-a@test.sn")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(customerId));
  }

  @Test
  void activeCompanyIsChosenOnTheServer() throws Exception {
    UserEntity sales = users.findByOidcSubject(SALES_A).orElseThrow();
    if (memberships.findByUserIdAndCompanyIdAndActiveTrue(sales.getId(), companyB).isEmpty()) {
      memberships.save(MembershipEntity.invite(
          companyB,
          sales.getEmail(),
          Role.DRIVER,
          sales));
    }

    mockMvc.perform(post("/api/v1/me/active-company")
        .with(token(SALES_A, sales.getEmail()))
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"companyId\":\"" + companyB + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.activeCompany.id").value(companyB.toString()))
        .andExpect(jsonPath("$.role").value("DRIVER"));

    mockMvc.perform(get("/api/v1/me").with(token(SALES_A, sales.getEmail())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.activeCompany.id").value(companyB.toString()));

    mockMvc.perform(post("/api/v1/me/active-company")
        .with(token(SALES_A, sales.getEmail()))
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"companyId\":\"" + companyA + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.role").value("SALES"));
  }

  private void bind(
      String subject,
      String email,
      String name,
      UUID companyId,
      Role role) {
    UserEntity user = users.save(UserEntity.create(subject, email, name));
    user.activateCompany(companyId);
    memberships.save(MembershipEntity.invite(companyId, email, role, user));
  }

  private int statusAfter(CountDownLatch start, String subject, String email) throws Exception {
    start.await(5, TimeUnit.SECONDS);
    return mockMvc.perform(get("/api/v1/me").with(token(subject, email)))
        .andReturn()
        .getResponse()
        .getStatus();
  }

  private static RequestPostProcessor token(String subject, String email) {
    return jwt().jwt(builder -> builder
        .subject(subject)
        .claim("email", email)
        .claim("name", email))
        .authorities(new SimpleGrantedAuthority("ROLE_USER"));
  }

  private static String companyBody(String tradeName) {
    return """
        {
          "tradeName": "%s",
          "legalName": "Raison sociale",
          "countryCode": "SN",
          "currencyCode": "XOF",
          "timeZone": "Africa/Dakar"
        }
        """.formatted(tradeName);
  }

  private static String customerBody(String code) {
    return """
        {
          "customerCode": "%s",
          "name": "Boutique Ndiaye",
          "phone": "+221770000000",
          "customerType": "SHOP",
          "creditLimit": "500000.00",
          "paymentTermDays": 14,
          "companyId": "00000000-0000-4000-8000-000000000099"
        }
        """.formatted(code);
  }

  private static String productBody(String sku, boolean twoBases) {
    return """
        {
          "sku": "%s",
          "name": "Riz brisé",
          "baseUnit": "KG",
          "salePrice": "15000.00",
          "stockAlertThreshold": "10",
          "units": [
            {
              "code": "KG",
              "name": "Kilogramme",
              "conversionFactor": "1",
              "isBase": true
            },
            {
              "code": "SAC",
              "name": "Sac 25 kg",
              "conversionFactor": "25",
              "isBase": %s,
              "salePrice": "15000.00"
            }
          ]
        }
        """.formatted(sku, twoBases);
  }
}
