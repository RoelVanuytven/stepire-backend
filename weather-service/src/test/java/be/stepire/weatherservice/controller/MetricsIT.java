package be.stepire.weatherservice.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.weatherservice.TestcontainersConfiguration;
import be.stepire.weatherservice.service.LibreWxrClient;
import be.stepire.weatherservice.service.MetNorwayClient;
import be.stepire.weatherservice.service.OpenWeatherMapClient;
import be.stepire.weatherservice.service.OperaClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Controleert dat de weather-service haar meetwaarden toont voor Prometheus op {@code
 * /actuator/prometheus}: verzoeken (met histogram voor de responstijd), JVM-geheugen en de naam van
 * de service als label. Daarnaast de eigen meetwaarden van de weerbronnen.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureMetrics
@Import(TestcontainersConfiguration.class)
class MetricsIT {

  @Autowired private MockMvc mockMvc;

  // De weerbronnen zijn nagemaakt (geen internet in de test): ze weten niets, dus de reserve
  // voor regen (OPERA) antwoordt "droog" en voor de temperatuur antwoordt niemand.
  @MockitoBean private LibreWxrClient libreWxrClient;
  @MockitoBean private OperaClient operaClient;
  @MockitoBean private MetNorwayClient metNorwayClient;
  @MockitoBean private OpenWeatherMapClient openWeatherMapClient;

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
        .andExpect(content().string(containsString("application=\"weather-service\"")));
  }

  @Test
  void testWeatherAnswersAreCountedPerSource() throws Exception {
    mockMvc
        .perform(get("/api/weather/bonus").param("lat", "51.17").param("lon", "5.17"))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/actuator/prometheus"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("stepire_weather_answers_total{")))
        .andExpect(content().string(containsString("source=\"EUMETNET OPERA\"")))
        .andExpect(content().string(containsString("source=\"geen\"")));
  }
}
