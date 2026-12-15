package be.stepire.weatherservice.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.weatherservice.TestcontainersConfiguration;
import be.stepire.weatherservice.dto.RadarFrame;
import be.stepire.weatherservice.dto.TemperatureReading;
import be.stepire.weatherservice.exception.WeatherSourceException;
import be.stepire.weatherservice.repository.WeatherCacheRepository;
import be.stepire.weatherservice.service.LibreWxrClient;
import be.stepire.weatherservice.service.MetNorwayClient;
import be.stepire.weatherservice.service.OpenWeatherMapClient;
import be.stepire.weatherservice.service.OperaClient;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Integratietest van de weather-service: de hele service met een echte Redis. De vier weerbronnen
 * zijn nagemaakt; de regels, de terugvalketen en de cache zijn echt.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class WeatherControllerIT {

  @Autowired private MockMvc mockMvc;
  @Autowired private WeatherCacheRepository cache;

  @MockitoBean private LibreWxrClient libreWxrClient;
  @MockitoBean private OperaClient operaClient;
  @MockitoBean private MetNorwayClient metNorwayClient;
  @MockitoBean private OpenWeatherMapClient openWeatherMapClient;

  private void radarSaysRain(boolean rain) {
    RadarFrame frame = new RadarFrame(Instant.now(), "https://radar.test/v2/radar/1");
    when(libreWxrClient.frames()).thenReturn(List.of(frame));
    when(libreWxrClient.precipitationAt(any(), anyDouble(), anyDouble())).thenReturn(rain);
  }

  private void temperatureIs(double celsius) {
    when(metNorwayClient.temperatureAt(anyDouble(), anyDouble(), any()))
        .thenReturn(Optional.of(new TemperatureReading(celsius, "MET Norway")));
  }

  @Test
  void testBonusNowWithRain() throws Exception {
    radarSaysRain(true);
    temperatureIs(6.2);

    mockMvc
        .perform(get("/api/weather/bonus").param("lat", "51.17").param("lon", "5.17"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.bonus").value("RAIN"))
        .andExpect(jsonPath("$.multiplier").value(1.5))
        .andExpect(jsonPath("$.raining").value(true))
        .andExpect(jsonPath("$.temperatureCelsius").value(6.2))
        .andExpect(jsonPath("$.source").value("LibreWXR + MET Norway"));
  }

  @Test
  void testWalkBonusFrostWhenRadarIsDown() throws Exception {
    when(libreWxrClient.frames()).thenThrow(new WeatherSourceException("plat", null));
    when(operaClient.precipitationAt(any(), anyDouble(), anyDouble()))
        .thenThrow(new WeatherSourceException("plat", null));
    temperatureIs(-3.5);
    Instant end = Instant.now();
    String body =
        """
        {"lat":51.17,"lon":5.17,"startedAt":"%s","endedAt":"%s"}
        """
            .formatted(end.minusSeconds(1800), end);

    mockMvc
        .perform(
            post("/api/internal/weather/walk-bonus")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.bonus").value("FROST"))
        .andExpect(jsonPath("$.raining").doesNotExist())
        .andExpect(jsonPath("$.source").value("MET Norway"));
  }

  @Test
  void testNoSourceMeansNoBonus() throws Exception {
    when(libreWxrClient.frames()).thenThrow(new WeatherSourceException("plat", null));
    when(operaClient.precipitationAt(any(), anyDouble(), anyDouble()))
        .thenThrow(new WeatherSourceException("plat", null));
    when(metNorwayClient.temperatureAt(anyDouble(), anyDouble(), any()))
        .thenThrow(new WeatherSourceException("plat", null));

    mockMvc
        .perform(get("/api/weather/bonus").param("lat", "51.17").param("lon", "5.17"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.bonus").value("NONE"))
        .andExpect(jsonPath("$.multiplier").value(1.0))
        .andExpect(jsonPath("$.source").value("geen bron"));
  }

  @Test
  void testInvalidLocationGives400() throws Exception {
    mockMvc
        .perform(get("/api/weather/bonus").param("lat", "51.17"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    mockMvc
        .perform(get("/api/weather/bonus").param("lat", "abc").param("lon", "5"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    mockMvc
        .perform(
            post("/api/internal/weather/walk-bonus")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"lat\":95,\"lon\":5}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  void testCacheKeepsValuesInRedis() {
    cache.put("weather:test", "waarde", Duration.ofMinutes(1));

    assertEquals(Optional.of("waarde"), cache.get("weather:test"));
    assertEquals(Optional.empty(), cache.get("weather:bestaat-niet"));
  }
}
