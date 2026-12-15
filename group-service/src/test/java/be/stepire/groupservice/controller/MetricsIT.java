package be.stepire.groupservice.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.groupservice.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Controleert dat de group-service haar meetwaarden toont voor Prometheus op {@code
 * /actuator/prometheus}: verzoeken (met histogram voor de responstijd), JVM-geheugen en de naam van
 * de service als label.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureMetrics
@Import(TestcontainersConfiguration.class)
class MetricsIT {

  @Autowired private MockMvc mockMvc;

  @Test
  void testPrometheusEndpointShowsRequestsAndJvmMemory() throws Exception {
    // Arrange: één gewoon verzoek, zodat er een verzoek geteld is
    mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());

    // Act + Assert
    mockMvc
        .perform(get("/actuator/prometheus"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("http_server_requests_seconds_bucket")))
        .andExpect(content().string(containsString("jvm_memory_used_bytes")))
        .andExpect(content().string(containsString("application=\"group-service\"")));
  }
}
