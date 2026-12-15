package be.stepire.weatherservice.service;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import be.stepire.weatherservice.TestWeather;
import be.stepire.weatherservice.dto.TemperatureReading;
import be.stepire.weatherservice.repository.WeatherCacheRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

/** Unit tests: OpenWeatherMap als reserve, enkel met een sleutel en enkel voor "nu". */
@ExtendWith(MockitoExtension.class)
class OpenWeatherMapClientUnitTest {

  private static final Instant NOW = Instant.parse("2026-12-15T06:30:00Z");

  @Mock private WeatherCacheRepository cache;

  private final RestClient.Builder builder = RestClient.builder();
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

  private OpenWeatherMapClient client(String key) {
    return new OpenWeatherMapClient(
        builder.build(),
        TestWeather.properties(key),
        cache,
        JsonMapper.builder().build(),
        Clock.fixed(NOW, ZoneOffset.UTC),
        new WeatherMetrics(new SimpleMeterRegistry()));
  }

  @Test
  void testWithoutKeyNothingIsAsked() {
    OpenWeatherMapClient client = client("");

    assertFalse(client.isConfigured());
    assertTrue(client.temperatureAt(51.17, 5.17, NOW).isEmpty());
    server.verify();
  }

  @Test
  void testWithKeyTheCurrentTemperatureIsRead() {
    when(cache.get(anyString())).thenReturn(Optional.empty());
    server
        .expect(requestTo(containsString("units=metric&appid=testsleutel")))
        .andRespond(withSuccess("{\"main\":{\"temp\":-1.2}}", MediaType.APPLICATION_JSON));

    Optional<TemperatureReading> result = client("testsleutel").temperatureAt(51.17, 5.17, NOW);

    assertEquals(Optional.of(new TemperatureReading(-1.2, "OpenWeatherMap")), result);
  }

  @Test
  void testTimeFarFromNowGivesNothing() {
    assertTrue(
        client("testsleutel").temperatureAt(51.17, 5.17, NOW.minusSeconds(3 * 3600)).isEmpty());
  }
}
