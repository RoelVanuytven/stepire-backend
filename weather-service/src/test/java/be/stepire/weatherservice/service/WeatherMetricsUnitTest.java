package be.stepire.weatherservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import be.stepire.weatherservice.exception.WeatherSourceException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

/** Unit tests van de meetwaarden van de weerbronnen. */
class WeatherMetricsUnitTest {

  private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
  private final WeatherMetrics metrics = new WeatherMetrics(registry);

  @Test
  void testSuccessfulCallIsTimedAsOk() {
    // Act
    String result = metrics.timed("MET Norway", () -> "antwoord");

    // Assert
    assertEquals("antwoord", result);
    assertEquals(1, timerCount("MET Norway", "ok"));
    assertEquals(0, timerCount("MET Norway", "error"));
  }

  @Test
  void testFailedCallIsTimedAsErrorAndTheErrorPassesThrough() {
    WeatherSourceException failure = new WeatherSourceException("niet bereikbaar", null);

    WeatherSourceException thrown =
        assertThrows(
            WeatherSourceException.class,
            () ->
                metrics.timed(
                    "LibreWXR",
                    () -> {
                      throw failure;
                    }));

    assertEquals(failure, thrown);
    assertEquals(1, timerCount("LibreWXR", "error"));
  }

  @Test
  void testAnswersAreCountedPerKindAndSource() {
    metrics.answered("temperature", "OpenWeatherMap");
    metrics.answered("temperature", "OpenWeatherMap");
    metrics.answered("rain", WeatherMetrics.NO_SOURCE);

    assertEquals(
        2.0,
        registry
            .counter("stepire.weather.answers", "kind", "temperature", "source", "OpenWeatherMap")
            .count());
    assertEquals(
        1.0, registry.counter("stepire.weather.answers", "kind", "rain", "source", "geen").count());
  }

  private long timerCount(String source, String outcome) {
    var timer =
        registry.find("stepire.weather.source").tag("source", source).tag("outcome", outcome);
    return timer.timer() == null ? 0 : timer.timer().count();
  }
}
