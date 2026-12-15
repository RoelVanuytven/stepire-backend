package be.stepire.weatherservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import be.stepire.weatherservice.TestWeather;
import be.stepire.weatherservice.dto.RainReading;
import be.stepire.weatherservice.dto.TemperatureReading;
import be.stepire.weatherservice.dto.WalkWeatherRequest;
import be.stepire.weatherservice.dto.WeatherBonus;
import be.stepire.weatherservice.dto.WeatherBonusResponse;
import be.stepire.weatherservice.exception.InvalidLocationException;
import be.stepire.weatherservice.mapper.WeatherBonusMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests: de regels van de weerbonus. */
@ExtendWith(MockitoExtension.class)
class WeatherBonusServiceUnitTest {

  private static final Instant NOW = Instant.parse("2026-12-15T07:00:00Z");

  @Mock private RainService rainService;
  @Mock private TemperatureService temperatureService;

  private WeatherBonusService service;

  @BeforeEach
  void setUp() {
    service =
        new WeatherBonusService(
            rainService,
            temperatureService,
            new WeatherBonusMapper(TestWeather.properties("")),
            TestWeather.properties(""),
            Clock.fixed(NOW, ZoneOffset.UTC));
  }

  private WeatherBonusResponse now(Optional<RainReading> rain, Optional<TemperatureReading> temp) {
    when(rainService.rainDuring(anyDouble(), anyDouble(), any(), any())).thenReturn(rain);
    when(temperatureService.temperatureAt(anyDouble(), anyDouble(), any())).thenReturn(temp);
    return service.now(51.17, 5.17);
  }

  @Test
  void testRainGivesRainBonus() {
    WeatherBonusResponse result =
        now(
            Optional.of(new RainReading(true, "LibreWXR")),
            Optional.of(new TemperatureReading(7.5, "MET Norway")));

    assertEquals(WeatherBonus.RAIN, result.bonus());
    assertEquals(1.5, result.multiplier());
    assertEquals("LibreWXR + MET Norway", result.source());
  }

  @Test
  void testRainGoesBeforeFrostAndOnlyOneBonusCounts() {
    WeatherBonusResponse result =
        now(
            Optional.of(new RainReading(true, "LibreWXR")),
            Optional.of(new TemperatureReading(-3, "MET Norway")));

    assertEquals(WeatherBonus.RAIN, result.bonus());
    assertEquals(1.5, result.multiplier());
  }

  @Test
  void testFrostBelowZero() {
    WeatherBonusResponse result =
        now(
            Optional.of(new RainReading(false, "LibreWXR")),
            Optional.of(new TemperatureReading(-0.1, "MET Norway")));

    assertEquals(WeatherBonus.FROST, result.bonus());
    assertEquals(-0.1, result.temperatureCelsius());
  }

  @Test
  void testNoBonusForHeatOrExactlyZero() {
    assertEquals(
        WeatherBonus.NONE,
        now(Optional.empty(), Optional.of(new TemperatureReading(36, "MET Norway"))).bonus());
  }

  @Test
  void testNoSourcesGivesNoBonus() {
    WeatherBonusResponse result = now(Optional.empty(), Optional.empty());

    assertEquals(WeatherBonus.NONE, result.bonus());
    assertEquals(1.0, result.multiplier());
    assertNull(result.raining());
    assertEquals("geen bron", result.source());
  }

  @Test
  void testWalkUsesWholeWalkForRainAndMiddleForTemperature() {
    Instant start = Instant.parse("2026-12-15T06:00:00Z");
    Instant end = Instant.parse("2026-12-15T07:00:00Z");
    when(rainService.rainDuring(51.17, 5.17, start, end)).thenReturn(Optional.empty());
    when(temperatureService.temperatureAt(eq(51.17), eq(5.17), eq(start.plusSeconds(1800))))
        .thenReturn(Optional.of(new TemperatureReading(-1, "MET Norway")));

    WeatherBonusResponse result = service.forWalk(new WalkWeatherRequest(51.17, 5.17, start, end));

    assertEquals(WeatherBonus.FROST, result.bonus());
  }

  @Test
  void testInvalidLocationIsRefused() {
    assertThrows(InvalidLocationException.class, () -> service.now(null, 5.0));
    assertThrows(InvalidLocationException.class, () -> service.now(91.0, 5.0));
  }
}
