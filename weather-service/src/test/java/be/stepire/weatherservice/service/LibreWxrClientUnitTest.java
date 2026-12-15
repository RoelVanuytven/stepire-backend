package be.stepire.weatherservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import be.stepire.weatherservice.TestWeather;
import be.stepire.weatherservice.dto.RadarFrame;
import be.stepire.weatherservice.exception.WeatherSourceException;
import be.stepire.weatherservice.repository.WeatherCacheRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

/** Unit tests: radarbeelden en tegels van LibreWXR, met een nagemaakte server. */
@ExtendWith(MockitoExtension.class)
class LibreWxrClientUnitTest {

  private static final String MAPS =
      """
      {"version":"2.0","host":"https://radar.test","radar":{"past":[
        {"time":1797313800,"path":"/v2/radar/1797313800"},
        {"time":1797313200,"path":"/v2/radar/1797313200"}]}}
      """;

  @Mock private WeatherCacheRepository cache;

  private MockRestServiceServer server;
  private LibreWxrClient client;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    client =
        new LibreWxrClient(
            builder.build(),
            TestWeather.properties(""),
            cache,
            JsonMapper.builder().build(),
            new TileMath(),
            new PngPixelReader(),
            new WeatherMetrics(new SimpleMeterRegistry()));
  }

  /** Tegel 131/85 op zoom 8 met neerslag op pixel (173, 130): Balen. */
  private static byte[] tileWithRainOnBalen() throws IOException {
    BufferedImage image = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
    image.setRGB(173, 130, 0xC03060C0);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ImageIO.write(image, "png", out);
    return out.toByteArray();
  }

  @Test
  void testFramesAreReadSortedAndCached() {
    when(cache.get("weather:librewxr:maps")).thenReturn(Optional.empty());
    server
        .expect(requestTo("https://radar.test/public/weather-maps.json"))
        .andRespond(withSuccess(MAPS, MediaType.APPLICATION_JSON));

    List<RadarFrame> frames = client.frames();

    assertEquals(2, frames.size());
    assertEquals(Instant.ofEpochSecond(1797313200), frames.getFirst().time());
    assertEquals("https://radar.test/v2/radar/1797313800", frames.getLast().path());
    verify(cache).put(eq("weather:librewxr:maps"), anyString(), eq(LibreWxrClient.MAPS_CACHE));
  }

  @Test
  void testPrecipitationReadsTheRightTileAndPixel() throws IOException {
    when(cache.get(anyString())).thenReturn(Optional.empty());
    RadarFrame frame =
        new RadarFrame(Instant.ofEpochSecond(1797313800), "https://radar.test/v2/radar/1797313800");
    server
        .expect(requestTo("https://radar.test/v2/radar/1797313800/256/8/131/85/2/0_0.png"))
        .andRespond(withSuccess(tileWithRainOnBalen(), MediaType.IMAGE_PNG));

    assertTrue(client.precipitationAt(frame, 51.17, 5.17));
    verify(cache)
        .put(
            eq("weather:librewxr:tile:1797313800:8:131:85"),
            anyString(),
            eq(LibreWxrClient.TILE_CACHE));
  }

  @Test
  void testCachedTileIsUsedWithoutCallingLibreWxr() throws IOException {
    String cached = java.util.Base64.getEncoder().encodeToString(tileWithRainOnBalen());
    when(cache.get("weather:librewxr:tile:1797313800:8:131:85")).thenReturn(Optional.of(cached));
    RadarFrame frame = new RadarFrame(Instant.ofEpochSecond(1797313800), "https://radar.test/x");

    assertFalse(client.precipitationAt(frame, 51.18, 5.18));
    server.verify();
  }

  @Test
  void testServerErrorBecomesWeatherSourceException() {
    when(cache.get(anyString())).thenReturn(Optional.empty());
    server
        .expect(requestTo("https://radar.test/public/weather-maps.json"))
        .andRespond(withServerError());

    assertThrows(WeatherSourceException.class, () -> client.frames());
  }
}
