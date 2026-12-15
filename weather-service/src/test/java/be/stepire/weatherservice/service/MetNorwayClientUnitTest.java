package be.stepire.weatherservice.service;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import be.stepire.weatherservice.TestWeather;
import be.stepire.weatherservice.dto.TemperatureReading;
import be.stepire.weatherservice.exception.WeatherSourceException;
import be.stepire.weatherservice.repository.WeatherCacheRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

/** Unit tests: temperatuur uit de uurvoorspelling van MET Norway. */
@ExtendWith(MockitoExtension.class)
class MetNorwayClientUnitTest {

  private static final String FORECAST =
      """
      {"properties":{"timeseries":[
        {"time":"2026-12-15T06:00:00Z","data":{"instant":{"details":{"air_temperature":-2.4}}}},
        {"time":"2026-12-15T07:00:00Z","data":{"instant":{"details":{"air_temperature":0.6}}}}]}}
      """;

  @Mock private WeatherCacheRepository cache;

  private MockRestServiceServer server;
  private MetNorwayClient client;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    client =
        new MetNorwayClient(
            builder.build(),
            TestWeather.properties(""),
            cache,
            JsonMapper.builder().build(),
            new WeatherMetrics(new SimpleMeterRegistry()));
  }

  @Test
  void testNearestHourIsUsedAndLocationIsRounded() {
    when(cache.get("weather:met:51.17:5.17")).thenReturn(Optional.empty());
    server
        .expect(requestTo(containsString("lat=51.17&lon=5.17")))
        .andRespond(withSuccess(FORECAST, MediaType.APPLICATION_JSON));

    Optional<TemperatureReading> result =
        client.temperatureAt(51.1712, 5.1698, Instant.parse("2026-12-15T06:20:00Z"));

    assertEquals(Optional.of(new TemperatureReading(-2.4, "MET Norway")), result);
    server.verify();
  }

  @Test
  void testTimeFarFromTheForecastGivesNothing() {
    when(cache.get(anyString())).thenReturn(Optional.of(FORECAST));

    assertTrue(client.temperatureAt(51.17, 5.17, Instant.parse("2026-12-15T03:00:00Z")).isEmpty());
  }

  @Test
  void testUnreadableAnswerIsAWeatherSourceException() {
    when(cache.get(anyString())).thenReturn(Optional.of("<html>fout</html>"));

    assertThrows(
        WeatherSourceException.class,
        () -> client.temperatureAt(51.17, 5.17, Instant.parse("2026-12-15T06:00:00Z")));
  }
}
