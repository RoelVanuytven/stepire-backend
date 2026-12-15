package be.stepire.weatherservice.service;

import be.stepire.weatherservice.dto.TemperatureReading;
import be.stepire.weatherservice.exception.WeatherSourceException;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * De temperatuur met een terugvalketen: eerst MET Norway, dan OpenWeatherMap (als er een sleutel
 * is). Antwoordt geen van beide, dan is de temperatuur onbekend en is er geen vrieskoubonus.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TemperatureService {

  private final MetNorwayClient metNorwayClient;
  private final OpenWeatherMapClient openWeatherMapClient;
  private final WeatherMetrics metrics;

  /**
   * De temperatuur op een plaats en tijdstip.
   *
   * @param lat breedtegraad
   * @param lon lengtegraad
   * @param time tijdstip
   * @return de temperatuur met haar bron, of leeg
   */
  public Optional<TemperatureReading> temperatureAt(double lat, double lon, Instant time) {
    Optional<TemperatureReading> reading = askSources(lat, lon, time);
    metrics.answered(
        "temperature", reading.map(TemperatureReading::source).orElse(WeatherMetrics.NO_SOURCE));
    return reading;
  }

  private Optional<TemperatureReading> askSources(double lat, double lon, Instant time) {
    try {
      Optional<TemperatureReading> met = metNorwayClient.temperatureAt(lat, lon, time);
      if (met.isPresent()) {
        return met;
      }
    } catch (WeatherSourceException ex) {
      log.warn("{}: {}; reserve proberen", MetNorwayClient.SOURCE, ex.getMessage());
    }
    try {
      return openWeatherMapClient.temperatureAt(lat, lon, time);
    } catch (WeatherSourceException ex) {
      log.warn("{}: {}", OpenWeatherMapClient.SOURCE, ex.getMessage());
      return Optional.empty();
    }
  }
}
