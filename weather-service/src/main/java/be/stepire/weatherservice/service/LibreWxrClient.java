package be.stepire.weatherservice.service;

import be.stepire.weatherservice.config.WeatherProperties;
import be.stepire.weatherservice.dto.RadarFrame;
import be.stepire.weatherservice.dto.TilePixel;
import be.stepire.weatherservice.exception.WeatherSourceException;
import be.stepire.weatherservice.repository.WeatherCacheRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Radar van LibreWXR (Rain Viewer-compatibel, gratis, CC-BY-4.0).
 *
 * <ol>
 *   <li>{@code /public/weather-maps.json} geeft de radarbeelden van de laatste 2 uur (om de 10
 *       minuten). Cache: 2 minuten.
 *   <li>Per beeld halen we de ene tegel (256 x 256 pixels) waarin de plaats ligt. Cache: 3 uur,
 *       want een oud beeld verandert niet meer en spelers in de buurt delen dezelfde tegel.
 *   <li>Een gekleurde pixel = neerslag op die plaats.
 * </ol>
 */
@Component
@RequiredArgsConstructor
public class LibreWxrClient {

  /** Naam van de bron in het antwoord. */
  public static final String SOURCE = "LibreWXR";

  static final Duration MAPS_CACHE = Duration.ofMinutes(2);
  static final Duration TILE_CACHE = Duration.ofHours(3);
  private static final String MAPS_KEY = "weather:librewxr:maps";

  private final RestClient weatherRestClient;
  private final WeatherProperties properties;
  private final WeatherCacheRepository cache;
  private final JsonMapper jsonMapper;
  private final TileMath tileMath;
  private final PngPixelReader pngPixelReader;
  private final WeatherMetrics metrics;

  /**
   * De radarbeelden van de laatste 2 uur.
   *
   * @return de beelden, oudste eerst
   * @throws WeatherSourceException als LibreWXR niet (bruikbaar) antwoordt
   */
  public List<RadarFrame> frames() {
    String body =
        cache
            .get(MAPS_KEY)
            .orElseGet(() -> {
              String fetched =
                  metrics.timed(
                      SOURCE,
                      () -> fetchText(properties.libreWxrUrl() + "/public/weather-maps.json"));
              cache.put(MAPS_KEY, fetched, MAPS_CACHE);
              return fetched;
            });
    try {
      JsonNode root = jsonMapper.readTree(body);
      String host = root.path("host").asString(properties.libreWxrUrl());
      List<RadarFrame> frames = new ArrayList<>();
      for (JsonNode frame : root.path("radar").path("past")) {
        frames.add(
            new RadarFrame(
                Instant.ofEpochSecond(frame.path("time").asLong()),
                host + frame.path("path").asString()));
      }
      if (frames.isEmpty()) {
        throw new WeatherSourceException("LibreWXR gaf geen radarbeelden", null);
      }
      frames.sort(Comparator.comparing(RadarFrame::time));
      return frames;
    } catch (JacksonException ex) {
      throw new WeatherSourceException("Antwoord van LibreWXR niet leesbaar", ex);
    }
  }

  /**
   * Toont het radarbeeld neerslag op deze plaats?
   *
   * @param frame het radarbeeld
   * @param lat breedtegraad
   * @param lon lengtegraad
   * @return true bij neerslag
   * @throws WeatherSourceException als de tegel niet op te halen of te lezen is
   */
  public boolean precipitationAt(RadarFrame frame, double lat, double lon) {
    TilePixel pixel = tileMath.pixelOf(lat, lon, properties.libreWxrZoom());
    String key =
        "weather:librewxr:tile:%d:%d:%d:%d"
            .formatted(frame.time().getEpochSecond(), pixel.zoom(), pixel.tileX(), pixel.tileY());
    byte[] png =
        cache
            .get(key)
            .map(Base64.getDecoder()::decode)
            .orElseGet(() -> {
              byte[] fetched = metrics.timed(SOURCE, () -> fetchTile(frame, pixel));
              cache.put(key, Base64.getEncoder().encodeToString(fetched), TILE_CACHE);
              return fetched;
            });
    return pngPixelReader.isColoured(png, pixel.pixelX(), pixel.pixelY());
  }

  private byte[] fetchTile(RadarFrame frame, TilePixel pixel) {
    String url =
        "%s/%d/%d/%d/%d/%d/0_0.png"
            .formatted(
                frame.path(),
                TileMath.TILE_SIZE,
                pixel.zoom(),
                pixel.tileX(),
                pixel.tileY(),
                properties.libreWxrColorScheme());
    try {
      byte[] body = weatherRestClient.get().uri(url).retrieve().body(byte[].class);
      if (body == null || body.length == 0) {
        throw new WeatherSourceException("Lege tegel van LibreWXR", null);
      }
      return body;
    } catch (RestClientException ex) {
      throw new WeatherSourceException("Tegel van LibreWXR niet op te halen", ex);
    }
  }

  private String fetchText(String url) {
    try {
      String body = weatherRestClient.get().uri(url).retrieve().body(String.class);
      if (body == null || body.isBlank()) {
        throw new WeatherSourceException("Leeg antwoord van LibreWXR", null);
      }
      return body;
    } catch (RestClientException ex) {
      throw new WeatherSourceException("LibreWXR niet bereikbaar", ex);
    }
  }
}
