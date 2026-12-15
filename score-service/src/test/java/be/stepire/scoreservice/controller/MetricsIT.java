package be.stepire.scoreservice.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.scoreservice.AbstractIT;
import org.junit.jupiter.api.Test;

/**
 * Controleert dat de score-service haar meetwaarden toont voor Prometheus op {@code
 * /actuator/prometheus}: verzoeken (met histogram voor de responstijd), JVM-geheugen en de naam van
 * de service als label.
 */
class MetricsIT extends AbstractIT {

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
        .andExpect(content().string(containsString("application=\"score-service\"")));
  }
}
