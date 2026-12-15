package be.stepire.weatherservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;

import be.stepire.weatherservice.dto.RadarFrame;
import be.stepire.weatherservice.dto.SourceCheckResponse;
import be.stepire.weatherservice.dto.TemperatureReading;
import be.stepire.weatherservice.exception.WeatherSourceException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests: elke weerbron apart controleren. */
@ExtendWith(MockitoExtension.class)
class SourceCheckServiceUnitTest {

  private static final Instant NOW = Instant.parse("2026-12-15T08:02:00Z");

  @Mock private LibreWxrClient libreWxrClient;
  @Mock private OperaClient operaClient;
  @Mock private MetNorwayClient metNorwayClient;
  @Mock private OpenWeatherMapClient openWeatherMapClient;
  @Spy private Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

  @InjectMocks private SourceCheckService service;

  @Test
  void testEachSourceIsReportedSeparately() {
    RadarFrame frame = new RadarFrame(NOW.minusSeconds(300), "https://radar.test/x");
    when(libreWxrClient.frames()).thenReturn(List.of(frame));
    when(libreWxrClient.precipitationAt(frame, 51.17, 5.17)).thenReturn(true);
    when(operaClient.precipitationAt(Instant.parse("2026-12-15T07:50:00Z"), 51.17, 5.17))
        .thenThrow(new WeatherSourceException("404", null));
    when(operaClient.precipitationAt(Instant.parse("2026-12-15T07:45:00Z"), 51.17, 5.17))
        .thenReturn(false);
    when(metNorwayClient.temperatureAt(anyDouble(), anyDouble(), any()))
        .thenThrow(new WeatherSourceException("MET Norway niet bereikbaar", null));
    when(openWeatherMapClient.isConfigured()).thenReturn(false);

    List<SourceCheckResponse> result = service.check(51.17, 5.17);

    assertEquals("OK", result.get(0).status());
    assertTrue(result.get(0).detail().endsWith("neerslag: ja"));
    assertEquals("OK", result.get(1).status());
    assertTrue(result.get(1).detail().contains("07:45"));
    assertEquals(
        new SourceCheckResponse("MET Norway", "FOUT", "MET Norway niet bereikbaar"), result.get(2));
    assertEquals("OVERGESLAGEN", result.get(3).status());
  }

  @Test
  void testTemperatureWithoutValue() {
    when(libreWxrClient.frames()).thenThrow(new WeatherSourceException("plat", null));
    when(operaClient.precipitationAt(any(), anyDouble(), anyDouble()))
        .thenThrow(new WeatherSourceException("plat", null));
    when(metNorwayClient.temperatureAt(anyDouble(), anyDouble(), any()))
        .thenReturn(Optional.of(new TemperatureReading(-1.5, "MET Norway")));
    when(openWeatherMapClient.isConfigured()).thenReturn(true);
    when(openWeatherMapClient.temperatureAt(anyDouble(), anyDouble(), any()))
        .thenReturn(Optional.empty());

    List<SourceCheckResponse> result = service.check(51.17, 5.17);

    assertEquals("FOUT", result.get(0).status());
    assertEquals("FOUT", result.get(1).status());
    assertEquals("-1.5 °C", result.get(2).detail());
    assertEquals("geen waarde voor nu", result.get(3).detail());
  }
}
