package com.distribos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(PostgresTestcontainersConfiguration.class)
class ApiFoundationTest {

  @Autowired
  private TestRestTemplate rest;

  @Test
  void healthIsPublic() {
    ResponseEntity<String> response = rest.getForEntity("/api/v1/health", String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).contains("\"status\":\"UP\"");
    assertThat(response.getHeaders().getFirst("X-Correlation-Id")).isNotBlank();
  }

  @Test
  void businessRouteRequiresAuthentication() {
    ResponseEntity<String> response = rest.getForEntity("/api/v1/customers", String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(response.getHeaders().getContentType())
        .isEqualTo(MediaType.valueOf("application/problem+json"));
    assertThat(response.getBody()).contains("UNAUTHENTICATED");
    assertThat(response.getBody()).contains("traceId");
  }

  @Test
  void openApiIsPublic() {
    ResponseEntity<String> response = rest.getForEntity("/v3/api-docs", String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).contains("DistribOS Africa API");
  }
}
