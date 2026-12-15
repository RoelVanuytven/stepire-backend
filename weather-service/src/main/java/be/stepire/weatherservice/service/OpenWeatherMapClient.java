package be.stepire.weatherservice.service;

import be.stepire.weatherservice.config.WeatherProperties;
import be.stepire.weatherservice.dto.TemperatureReading;
import be.stepire.weatherservice.exception.WeatherSourceException;
import be.stepire.weatherservice.repository.WeatherCacheRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reserve voor de temperatuur: het weer van nu bij OpenWeatherMap. Werkt enkel met een sleutel
 * ({@code OPENWEATHERMAP_API_KEY}, enkel op de server). Zonder sleutel slaan we deze bron over.
 *
 * <p>Geeft enkel "nu": voor een tijdstip dat meer dan 90 minuten van nu ligt, is er geen antwoord.
 * Cache per plaats: 10 minuten.
 */
@Component
@RequiredArgsConstructor
public class OpenWeatherMapClient {

  /** Naam van de bron in het antwoord. */
  public static final String SOURCE = "OpenWeatherMap";

  static final Duration CURRENT_CACHE = Duration.ofMinutes(10);

  private final RestClient weatherRestClient;
  private final WeatherProperties properties;
  private final WeatherCacheRepository cache;
  private final JsonMapper jsonMapper;
  private final Clock clock;
  private final WeatherMetrics metrics;

  /**
   * Staat er een sleutel in de instellingen?
   *
   * @return true als deze reserve bruikbaar is
   */
  public boolean isConfigured() {
    return properties.openWeatherMapApiKey() != null
        && !properties.openWeatherMapApiKey().isBlank();
  }

  /**
   * De temperatuur van nu, als het gevraagde tijdstip dicht genoeg bij nu ligt.
   *
   * @param lat breedtegraad
   * @param lon lengtegraad
   * @param time tijdstip
   * @return de temperatuur, of leeg zonder sleutel of als het tijdstip te ver van nu ligt
   * @throws WeatherSourceException als OpenWeatherMap niet (bruikbaar) antwoordt
   */
  public Optional<TemperatureReading> temperatureAt(double lat, double lon, Instant time) {
    if (!isConfigured()
        || Duration.between(time, clock.instant()).abs().compareTo(MetNorwayClient.MAX_DISTANCE)
            > 0) {
      return Optional.empty();
    }
    String latText = String.format(Locale.ROOT, "%.2f", lat);
    String lonText = String.format(Locale.ROOT, "%.2f", lon);
    String key = "weather:owm:" + latText + ":" + lonText;
    String body =
        cache
            .get(key)
            .orElseGet(() -> {
              String fetched = metrics.timed(SOURCE, () -> fetch(latText, lonText));
              cache.put(key, fetched, CURRENT_CACHE);
              return fetched;
            });
    try {
      JsonNode temperature = jsonMapper.readTree(body).path("main").path("temp");
      if (!temperature.isNumber()) {
        throw new WeatherSourceException("OpenWeatherMap gaf geen temperatuur", null);
      }
      return Optional.of(new TemperatureReading(temperature.asDouble(), SOURCE));
    } catch (JacksonException ex) {
      throw new WeatherSourceException("Antwoord van OpenWeatherMap niet leesbaar", ex);
    }
  }

  private String fetch(String lat, String lon) {
    try {
      String body =
          weatherRestClient
              .get()
              .uri(
                  properties.openWeatherMapUrl() + "?lat={lat}&lon={lon}&units=metric&appid={key}",
                  lat,
                  lon,
                  properties.openWeatherMapApiKey())
              .retrieve()
              .body(String.class);
      if (body == null || body.isBlank()) {
        throw new WeatherSourceException("Leeg antwoord van OpenWeatherMap", null);
      }
      return body;
    } catch (RestClientException ex) {
      // Bewust zonder het adres: daarin staat de sleutel.
      throw new WeatherSourceException("OpenWeatherMap niet bereikbaar", null);
    }
  }
}
