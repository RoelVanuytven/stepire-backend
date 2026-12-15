package be.stepire.weatherservice;

import be.stepire.weatherservice.config.WeatherProperties;
import java.time.Duration;

/** Vaste instellingen voor de tests, met nepadressen voor alle weerbronnen. */
public final class TestWeather {

  /** Adres van de nagemaakte LibreWXR. */
  public static final String LIBRE_WXR = "https://radar.test";

  /** Adres van de nagemaakte MET Norway. */
  public static final String MET = "https://met.test/compact";

  /** Adres van de nagemaakte OpenWeatherMap. */
  public static final String OWM = "https://owm.test/weather";

  private TestWeather() {}

  /**
   * Instellingen zoals op de server, maar met nepadressen.
   *
   * @param openWeatherMapKey sleutel voor OpenWeatherMap, of leeg
   * @return de instellingen
   */
  public static WeatherProperties properties(String openWeatherMapKey) {
    return new WeatherProperties(
        "Stepire-test",
        Duration.ofSeconds(2),
        1.5,
        0,
        6,
        LIBRE_WXR,
        8,
        2,
        "https://opera.test",
        10,
        MET,
        OWM,
        openWeatherMapKey);
  }
}
