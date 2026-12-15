package be.stepire.weatherservice.service;

import be.stepire.weatherservice.config.WeatherProperties;
import be.stepire.weatherservice.dto.TemperatureReading;
import be.stepire.weatherservice.exception.WeatherSourceException;
import be.stepire.weatherservice.repository.WeatherCacheRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Temperatuur van MET Norway (het Noorse KMI; gratis, vraagt een herkenbare User-Agent en caching).
 * De uurvoorspelling begint bij het huidige uur; we nemen het uur dat het dichtst bij het gevraagde
 * tijdstip ligt.
 *
 * <p>Cache per plaats (afgerond op 0,01 graad, ongeveer 1 km): 30 minuten.
 */
@Component
@RequiredArgsConstructor
public class MetNorwayClient {

  /** Naam van de bron in het antwoord. */
  public static final String SOURCE = "MET Norway";

  static final Duration FORECAST_CACHE = Duration.ofMinutes(30);

  /** Hoe ver het dichtste uur hoogstens van het gevraagde tijdstip mag liggen. */
  static final Duration MAX_DISTANCE = Duration.ofMinutes(90);

  private final RestClient weatherRestClient;
  private final WeatherProperties properties;
  private final WeatherCacheRepository cache;
  private final JsonMapper jsonMapper;
  private final WeatherMetrics metrics;

  /**
   * De temperatuur op een plaats en tijdstip.
   *
   * @param lat breedtegraad
   * @param lon lengtegraad
   * @param time tijdstip
   * @return de temperatuur, of leeg als de voorspelling dat tijdstip niet dekt
   * @throws WeatherSourceException als MET Norway niet (bruikbaar) antwoordt
   */
  public Optional<TemperatureReading> temperatureAt(double lat, double lon, Instant time) {
    String latText = String.format(Locale.ROOT, "%.2f", lat);
    String lonText = String.format(Locale.ROOT, "%.2f", lon);
    String key = "weather:met:" + latText + ":" + lonText;
    String body =
        cache
            .get(key)
            .orElseGet(() -> {
              String fetched = metrics.timed(SOURCE, () -> fetch(latText, lonText));
              cache.put(key, fetched, FORECAST_CACHE);
              return fetched;
            });
    try {
      JsonNode best = null;
      Duration bestDistance = MAX_DISTANCE;
      for (JsonNode entry : jsonMapper.readTree(body).path("properties").path("timeseries")) {
        Duration distance =
            Duration.between(Instant.parse(entry.path("time").asString()), time).abs();
        if (distance.compareTo(bestDistance) <= 0) {
          best = entry;
          bestDistance = distance;
        }
      }
      if (best == null) {
        return Optional.empty();
      }
      JsonNode temperature =
          best.path("data").path("instant").path("details").path("air_temperature");
      if (!temperature.isNumber()) {
        throw new WeatherSourceException("MET Norway gaf geen temperatuur", null);
      }
      return Optional.of(new TemperatureReading(temperature.asDouble(), SOURCE));
    } catch (WeatherSourceException ex) {
      throw ex;
    } catch (RuntimeException ex) {
      // JSON of tijdstip niet leesbaar
      throw new WeatherSourceException("Antwoord van MET Norway niet leesbaar", ex);
    }
  }

  private String fetch(String lat, String lon) {
    try {
      String body =
          weatherRestClient
              .get()
              .uri(properties.metNorwayUrl() + "?lat={lat}&lon={lon}", lat, lon)
              .retrieve()
              .body(String.class);
      if (body == null || body.isBlank()) {
        throw new WeatherSourceException("Leeg antwoord van MET Norway", null);
      }
      return body;
    } catch (RestClientException ex) {
      throw new WeatherSourceException("MET Norway niet bereikbaar", ex);
    }
  }
}
