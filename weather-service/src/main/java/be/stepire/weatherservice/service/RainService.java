package be.stepire.weatherservice.service;

import be.stepire.weatherservice.config.WeatherProperties;
import be.stepire.weatherservice.dto.RadarFrame;
import be.stepire.weatherservice.dto.RainReading;
import be.stepire.weatherservice.exception.WeatherSourceException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Regende het? Met een terugvalketen: eerst LibreWXR, dan EUMETNET OPERA.
 *
 * <ul>
 *   <li>LibreWXR: de radarbeelden tijdens de wandeling (hoogstens 6). Het regende als minstens de
 *       helft van die beelden neerslag toont op het midden van de wandeling.
 *   <li>OPERA (als LibreWXR niet antwoordt of geen beeld van dat moment meer heeft): het beeld het
 *       dichtst bij het midden van de wandeling. Een nieuw beeld staat er pas na enkele minuten,
 *       daarom proberen we ook 5 en 10 minuten vroeger.
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RainService {

  /** OPERA bewaart de beelden van de laatste 24 uur. */
  static final Duration OPERA_HISTORY = Duration.ofHours(23);

  /** Zo lang duurt het ongeveer voor een OPERA-beeld verschijnt. */
  static final Duration OPERA_DELAY = Duration.ofMinutes(10);

  private static final Duration OPERA_STEP = Duration.ofMinutes(5);
  private static final int OPERA_TRIES = 3;

  private final LibreWxrClient libreWxrClient;
  private final OperaClient operaClient;
  private final FrameSelector frameSelector;
  private final WeatherProperties properties;
  private final Clock clock;
  private final WeatherMetrics metrics;

  /**
   * Regende het op deze plaats tussen twee tijdstippen? Voor "nu" zijn beide tijdstippen gelijk.
   *
   * @param lat breedtegraad
   * @param lon lengtegraad
   * @param from begin
   * @param to einde
   * @return het antwoord met de radar die het gaf, of leeg als geen enkele radar het weet
   */
  public Optional<RainReading> rainDuring(double lat, double lon, Instant from, Instant to) {
    Optional<RainReading> reading = askSources(lat, lon, from, to);
    metrics.answered("rain", reading.map(RainReading::source).orElse(WeatherMetrics.NO_SOURCE));
    return reading;
  }

  private Optional<RainReading> askSources(double lat, double lon, Instant from, Instant to) {
    try {
      Optional<RainReading> libre = fromLibreWxr(lat, lon, from, to);
      if (libre.isPresent()) {
        return libre;
      }
    } catch (WeatherSourceException ex) {
      log.warn("{}: {}; reserve proberen", LibreWxrClient.SOURCE, ex.getMessage());
    }
    return fromOpera(lat, lon, from, to);
  }

  private Optional<RainReading> fromLibreWxr(double lat, double lon, Instant from, Instant to) {
    List<RadarFrame> frames =
        frameSelector.select(
            libreWxrClient.frames(), RadarFrame::time, from, to, properties.maxFramesPerWalk());
    if (frames.isEmpty()) {
      return Optional.empty();
    }
    long wet =
        frames.stream().filter(frame -> libreWxrClient.precipitationAt(frame, lat, lon)).count();
    return Optional.of(new RainReading(wet * 2 >= frames.size(), LibreWxrClient.SOURCE));
  }

  private Optional<RainReading> fromOpera(double lat, double lon, Instant from, Instant to) {
    Instant now = clock.instant();
    Instant middle = from.plus(Duration.between(from, to).dividedBy(2));
    if (middle.isBefore(now.minus(OPERA_HISTORY))) {
      return Optional.empty();
    }
    Instant latest = now.minus(OPERA_DELAY);
    Instant time = floorToFiveMinutes(middle.isAfter(latest) ? latest : middle);
    for (int attempt = 0; attempt < OPERA_TRIES; attempt++) {
      try {
        boolean wet = operaClient.precipitationAt(time, lat, lon);
        return Optional.of(new RainReading(wet, OperaClient.SOURCE));
      } catch (WeatherSourceException ex) {
        log.warn("{} {}: {}", OperaClient.SOURCE, time, ex.getMessage());
        time = time.minus(OPERA_STEP);
      }
    }
    return Optional.empty();
  }

  private Instant floorToFiveMinutes(Instant time) {
    Instant minute = time.truncatedTo(ChronoUnit.MINUTES);
    long extra = minute.getEpochSecond() / 60 % 5;
    return minute.minus(Duration.ofMinutes(extra));
  }
}
