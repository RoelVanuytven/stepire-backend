package be.stepire.weatherservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.weatherservice.TestWeather;
import be.stepire.weatherservice.dto.RadarFrame;
import be.stepire.weatherservice.dto.RainReading;
import be.stepire.weatherservice.exception.WeatherSourceException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests: regen met de terugvalketen LibreWXR, dan OPERA. */
@ExtendWith(MockitoExtension.class)
class RainServiceUnitTest {

  private static final Instant NOW = Instant.parse("2026-12-15T08:02:00Z");
  private static final double LAT = 51.17;
  private static final double LON = 5.17;

  @Mock private LibreWxrClient libreWxrClient;
  @Mock private OperaClient operaClient;

  private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
  private final WeatherMetrics metrics = new WeatherMetrics(registry);
  private RainService service;
  private final List<RadarFrame> frames = new ArrayList<>();

  @BeforeEach
  void setUp() {
    service =
        new RainService(
            libreWxrClient,
            operaClient,
            new FrameSelector(),
            TestWeather.properties(""),
            Clock.fixed(NOW, ZoneOffset.UTC),
            metrics);
    // Beelden om de 10 minuten van 06:00 tot 07:50.
    for (int i = 0; i < 12; i++) {
      Instant time = Instant.parse("2026-12-15T06:00:00Z").plusSeconds(600L * i);
      frames.add(new RadarFrame(time, "https://radar.test/v2/radar/" + time.getEpochSecond()));
    }
  }

  @Test
  void testRainWhenAtLeastHalfOfTheFramesShowPrecipitation() {
    when(libreWxrClient.frames()).thenReturn(frames);
    // Wandeling 07:00-07:30: beelden 07:00, 07:10, 07:20, 07:30; twee met regen.
    when(libreWxrClient.precipitationAt(any(), eq(LAT), eq(LON)))
        .thenReturn(true, false, true, false);

    Optional<RainReading> result =
        service.rainDuring(
            LAT, LON, Instant.parse("2026-12-15T07:00:00Z"), Instant.parse("2026-12-15T07:30:00Z"));

    assertEquals(Optional.of(new RainReading(true, "LibreWXR")), result);
    verify(operaClient, never()).precipitationAt(any(), anyDouble(), anyDouble());
  }

  @Test
  void testOperaTakesOverWhenLibreWxrIsDown() {
    when(libreWxrClient.frames()).thenThrow(new WeatherSourceException("plat", null));
    // Midden 07:15 -> beeld 07:15; dat bestaat nog niet, dus 07:10.
    when(operaClient.precipitationAt(Instant.parse("2026-12-15T07:15:00Z"), LAT, LON))
        .thenThrow(new WeatherSourceException("404", null));
    when(operaClient.precipitationAt(Instant.parse("2026-12-15T07:10:00Z"), LAT, LON))
        .thenReturn(false);

    Optional<RainReading> result =
        service.rainDuring(
            LAT, LON, Instant.parse("2026-12-15T07:00:00Z"), Instant.parse("2026-12-15T07:30:00Z"));

    assertEquals(Optional.of(new RainReading(false, "EUMETNET OPERA")), result);
    assertEquals(1.0, answers("EUMETNET OPERA"), "de reserve werd gebruikt");
    assertEquals(0.0, answers(LibreWxrClient.SOURCE));
  }

  @Test
  void testNowUsesTheNewestOperaImageThatCanExist() {
    when(libreWxrClient.frames()).thenThrow(new WeatherSourceException("plat", null));
    // Nu 08:02 -> hoogstens 07:52 -> beeld 07:50.
    when(operaClient.precipitationAt(Instant.parse("2026-12-15T07:50:00Z"), LAT, LON))
        .thenReturn(true);

    assertTrue(service.rainDuring(LAT, LON, NOW, NOW).orElseThrow().raining());
  }

  @Test
  void testNothingKnownWhenBothRadarsFail() {
    when(libreWxrClient.frames()).thenThrow(new WeatherSourceException("plat", null));
    when(operaClient.precipitationAt(any(), anyDouble(), anyDouble()))
        .thenThrow(new WeatherSourceException("plat", null));

    assertTrue(service.rainDuring(LAT, LON, NOW, NOW).isEmpty());
    assertEquals(1.0, answers(WeatherMetrics.NO_SOURCE));
  }

  @Test
  void testWalkOlderThanOperaHistoryIsUnknown() {
    when(libreWxrClient.frames()).thenReturn(frames);
    Instant yesterday = NOW.minusSeconds(26 * 3600);

    assertTrue(service.rainDuring(LAT, LON, yesterday, yesterday.plusSeconds(1800)).isEmpty());
    verify(operaClient, never()).precipitationAt(any(), anyDouble(), anyDouble());
  }

  private double answers(String source) {
    return registry.counter("stepire.weather.answers", "kind", "rain", "source", source).count();
  }
}
