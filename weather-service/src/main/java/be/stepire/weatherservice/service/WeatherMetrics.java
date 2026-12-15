package be.stepire.weatherservice.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Meetwaarden van de weerbronnen voor Prometheus en Grafana.
 *
 * <ul>
 *   <li>{@code stepire_weather_source_seconds{source, outcome}}: hoe lang een aanvraag bij een
 *       weerbron duurde, met {@code outcome} = {@code ok} of {@code error}. Enkel echte aanvragen
 *       over het internet, niet wat uit de cache in Redis komt.
 *   <li>{@code stepire_weather_answers_total{kind, source}}: welke bron uiteindelijk het antwoord
 *       gaf, per soort ({@code rain} of {@code temperature}). Is de bron een reserve (OPERA,
 *       OpenWeatherMap), dan werd de reserve gebruikt; {@code source="geen"} = niemand wist het.
 * </ul>
 */
@Component
public class WeatherMetrics {

  /** Bron in {@code stepire_weather_answers_total} als geen enkele bron antwoordde. */
  public static final String NO_SOURCE = "geen";

  private final MeterRegistry registry;

  /**
   * Maakt de meetwaarden.
   *
   * @param registry waar Micrometer de meetwaarden bijhoudt
   */
  public WeatherMetrics(MeterRegistry registry) {
    this.registry = registry;
  }

  /**
   * Voert een aanvraag bij een weerbron uit en meet hoe lang ze duurde en of ze lukte.
   *
   * @param source naam van de bron, bv. {@code LibreWXR}
   * @param call de aanvraag
   * @param <T> wat de aanvraag teruggeeft
   * @return het resultaat van de aanvraag
   */
  public <T> T timed(String source, Supplier<T> call) {
    Timer.Sample sample = Timer.start(registry);
    String outcome = "error";
    try {
      T result = call.get();
      outcome = "ok";
      return result;
    } finally {
      sample.stop(
          Timer.builder("stepire.weather.source")
              .description("Duur van een aanvraag bij een weerbron")
              .tag("source", source)
              .tag("outcome", outcome)
              .publishPercentileHistogram()
              .register(registry));
    }
  }

  /**
   * Telt welke bron het antwoord gaf.
   *
   * @param kind {@code rain} of {@code temperature}
   * @param source de bron die antwoordde, of {@link #NO_SOURCE}
   */
  public void answered(String kind, String source) {
    Counter.builder("stepire.weather.answers")
        .description("Welke weerbron het antwoord gaf (een reserve = de reserve werd gebruikt)")
        .tag("kind", kind)
        .tag("source", source)
        .register(registry)
        .increment();
  }
}
