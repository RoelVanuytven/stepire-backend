package be.stepire.apigateway;

import static org.hamcrest.Matchers.containsString;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Controleert de meetwaarden van de gateway voor Prometheus: te lezen op de aparte beheerpoort,
 * maar niet op de gewone poort (die via Caddy van het internet bereikbaar is).
 */
class MetricsIT extends AbstractGatewayIT {

  @LocalManagementPort private int managementPort;

  @Test
  void testPrometheusEndpointOnManagementPortShowsRequestsAndJvmMemory() {
    // Arrange: één gewoon verzoek via de gateway
    webTestClient.get().uri("/auth/status").exchange().expectStatus().isOk();

    // Act + Assert
    WebTestClient.bindToServer()
        .baseUrl("http://localhost:" + managementPort)
        .build()
        .get()
        .uri("/actuator/prometheus")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody(String.class)
        .value(containsString("http_server_requests_seconds_bucket"))
        .value(containsString("jvm_memory_used_bytes"))
        .value(containsString("application=\"api-gateway\""));
  }

  @Test
  void testPrometheusEndpointIsNotOnThePublicPort() {
    webTestClient.get().uri("/actuator/prometheus").exchange().expectStatus().isNotFound();
  }
}
