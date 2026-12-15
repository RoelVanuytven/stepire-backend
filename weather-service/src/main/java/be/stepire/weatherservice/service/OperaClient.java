package be.stepire.weatherservice.service;

import be.stepire.weatherservice.config.WeatherProperties;
import be.stepire.weatherservice.exception.WeatherSourceException;
import be.stepire.weatherservice.repository.WeatherCacheRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Reserve voor regen: de Europese radar van EUMETNET OPERA (open data, laatste 24 uur). Elke 5
 * minuten verschijnt een beeld met de hoogste reflectiviteit (dBZ) van heel Europa.
 *
 * <p>Een beeld is een groot bestand. We halen het daarom enkel als LibreWXR niet antwoordt, lezen
 * er één pixel uit en bewaren enkel het resultaat (regen ja/nee) 3 uur in de cache.
 */
@Component
@RequiredArgsConstructor
public class OperaClient {

  /** Naam van de bron in het antwoord. */
  public static final String SOURCE = "EUMETNET OPERA";

  static final Duration RESULT_CACHE = Duration.ofHours(3);
  private static final DateTimeFormatter DAY =
      DateTimeFormatter.ofPattern("yyyy/MM/dd").withZone(ZoneOffset.UTC);
  private static final DateTimeFormatter STAMP =
      DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmm").withZone(ZoneOffset.UTC);

  private final RestClient weatherRestClient;
  private final WeatherProperties properties;
  private final WeatherCacheRepository cache;
  private final OperaFileReader fileReader;
  private final WeatherMetrics metrics;

  /**
   * Regende het op deze plaats volgens het OPERA-beeld van dit tijdstip?
   *
   * @param time tijdstip van het beeld (een veelvoud van 5 minuten, UTC)
   * @param lat breedtegraad
   * @param lon lengtegraad
   * @return true als de reflectiviteit minstens de drempel uit de instellingen haalt
   * @throws WeatherSourceException als het beeld (nog) niet bestaat of niet te lezen is
   */
  public boolean precipitationAt(Instant time, double lat, double lon) {
    String key =
        String.format(Locale.ROOT, "weather:opera:%d:%.2f:%.2f", time.getEpochSecond(), lat, lon);
    Optional<String> cached = cache.get(key);
    if (cached.isPresent()) {
      return "1".equals(cached.get());
    }
    Path file = metrics.timed(SOURCE, () -> download(urlOf(time)));
    try {
      boolean wet = fileReader.dbzAt(file, lat, lon) >= properties.operaRainFromDbz();
      cache.put(key, wet ? "1" : "0", RESULT_CACHE);
      return wet;
    } finally {
      deleteQuietly(file);
    }
  }

  /**
   * Adres van het beeld van een tijdstip, bv. {@code .../2026/12/15/OPERA/COMP/
   * OPERA@20261215T0610@0@DBZH.h5}.
   *
   * @param time tijdstip van het beeld
   * @return het adres
   */
  String urlOf(Instant time) {
    return "%s/%s/OPERA/COMP/OPERA@%s@0@DBZH.h5"
        .formatted(properties.operaUrl(), DAY.format(time), STAMP.format(time));
  }

  private Path download(String url) {
    try {
      Path file = Files.createTempFile("opera-", ".h5");
      try {
        weatherRestClient
            .get()
            .uri(url)
            .exchange((request, response) -> {
              if (response.getStatusCode().isError()) {
                throw new WeatherSourceException(
                    "OPERA-beeld niet beschikbaar (" + response.getStatusCode().value() + ")",
                    null);
              }
              Files.copy(response.getBody(), file, StandardCopyOption.REPLACE_EXISTING);
              return file;
            });
        return file;
      } catch (RuntimeException ex) {
        deleteQuietly(file);
        throw ex;
      }
    } catch (IOException | RestClientException ex) {
      throw new WeatherSourceException("OPERA niet bereikbaar", ex);
    }
  }

  private void deleteQuietly(Path file) {
    try {
      Files.deleteIfExists(file);
    } catch (IOException ex) {
      // tijdelijk bestand: het besturingssysteem ruimt het later op
    }
  }
}
