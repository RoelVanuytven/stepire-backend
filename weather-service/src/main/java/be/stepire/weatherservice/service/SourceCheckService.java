package be.stepire.weatherservice.service;

import be.stepire.weatherservice.dto.RadarFrame;
import be.stepire.weatherservice.dto.SourceCheckResponse;
import be.stepire.weatherservice.dto.TemperatureReading;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Controleert elke weerbron apart, ook de reserves die normaal niet gebruikt worden. Zo zie je op
 * de server meteen of LibreWXR, OPERA, MET Norway en OpenWeatherMap bereikbaar zijn en of hun
 * antwoord leesbaar is.
 */
@Service
@RequiredArgsConstructor
public class SourceCheckService {

  static final String OK = "OK";
  static final String ERROR = "FOUT";
  static final String SKIPPED = "OVERGESLAGEN";

  private final LibreWxrClient libreWxrClient;
  private final OperaClient operaClient;
  private final MetNorwayClient metNorwayClient;
  private final OpenWeatherMapClient openWeatherMapClient;
  private final Clock clock;

  /**
   * Controleert de vier bronnen op een plaats.
   *
   * @param lat breedtegraad
   * @param lon lengtegraad
   * @return per bron het resultaat
   */
  public List<SourceCheckResponse> check(double lat, double lon) {
    Instant now = clock.instant();
    return List.of(
        attempt(LibreWxrClient.SOURCE, () -> libreWxr(lat, lon)),
        attempt(OperaClient.SOURCE, () -> opera(lat, lon, now)),
        attempt(
            MetNorwayClient.SOURCE,
            () -> temperature(metNorwayClient.temperatureAt(lat, lon, now))),
        openWeatherMapClient.isConfigured()
            ? attempt(
                OpenWeatherMapClient.SOURCE,
                () -> temperature(openWeatherMapClient.temperatureAt(lat, lon, now)))
            : new SourceCheckResponse(OpenWeatherMapClient.SOURCE, SKIPPED, "geen sleutel"));
  }

  private String libreWxr(double lat, double lon) {
    RadarFrame newest = libreWxrClient.frames().getLast();
    boolean wet = libreWxrClient.precipitationAt(newest, lat, lon);
    return "beeld " + newest.time() + ", neerslag: " + (wet ? "ja" : "nee");
  }

  private String opera(double lat, double lon, Instant now) {
    Instant time = fiveMinutes(now.minus(RainService.OPERA_DELAY));
    RuntimeException last = null;
    for (int attempt = 0; attempt < 3; attempt++) {
      try {
        boolean wet = operaClient.precipitationAt(time, lat, lon);
        return "beeld " + time + ", neerslag: " + (wet ? "ja" : "nee");
      } catch (RuntimeException ex) {
        last = ex;
        time = time.minus(Duration.ofMinutes(5));
      }
    }
    throw last;
  }

  private String temperature(Optional<TemperatureReading> reading) {
    return reading.map(value -> value.celsius() + " °C").orElse("geen waarde voor nu");
  }

  private SourceCheckResponse attempt(String source, Supplier<String> check) {
    try {
      return new SourceCheckResponse(source, OK, check.get());
    } catch (RuntimeException ex) {
      String cause = ex.getCause() == null ? "" : " (" + ex.getCause().getMessage() + ")";
      return new SourceCheckResponse(source, ERROR, ex.getMessage() + cause);
    }
  }

  private Instant fiveMinutes(Instant time) {
    Instant minute = time.truncatedTo(ChronoUnit.MINUTES);
    return minute.minus(Duration.ofMinutes(minute.getEpochSecond() / 60 % 5));
  }
}
