package be.stepire.weatherservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import be.stepire.weatherservice.TestWeather;
import be.stepire.weatherservice.dto.RadarFrame;
import be.stepire.weatherservice.dto.RadarResponse;
import be.stepire.weatherservice.exception.RadarUnavailableException;
import be.stepire.weatherservice.exception.WeatherSourceException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests: het nieuwste radarbeeld als tegels voor de kaart. */
@ExtendWith(MockitoExtension.class)
class RadarServiceUnitTest {

  @Mock private LibreWxrClient libreWxrClient;

  @Test
  void testNewestFrameAsTileUrl() {
    when(libreWxrClient.frames())
        .thenReturn(
            List.of(
                new RadarFrame(Instant.parse("2026-12-15T08:50:00Z"), "https://r.example/v2/a"),
                new RadarFrame(Instant.parse("2026-12-15T09:00:00Z"), "https://r.example/v2/b")));
    RadarService service = new RadarService(libreWxrClient, TestWeather.properties(""));

    RadarResponse radar = service.latest();

    assertEquals(Instant.parse("2026-12-15T09:00:00Z"), radar.time());
    assertEquals(
        "https://r.example/v2/b/256/{z}/{x}/{y}/"
            + TestWeather.properties("").libreWxrColorScheme()
            + "/1_0.png",
        radar.tileUrl());
    assertEquals(RadarService.ATTRIBUTION, radar.attribution());
  }

  @Test
  void testNoRadarGives503() {
    when(libreWxrClient.frames()).thenThrow(new WeatherSourceException("weg", null));
    RadarService service = new RadarService(libreWxrClient, TestWeather.properties(""));

    assertThrows(RadarUnavailableException.class, service::latest);
  }
}
