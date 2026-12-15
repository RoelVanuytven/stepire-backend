package be.stepire.weatherservice.exception;

/**
 * Een weerbron antwoordde niet of gaf iets onbruikbaars. Gaat nooit naar de app: de service neemt
 * dan de reserve, of geeft geen bonus.
 */
public class WeatherSourceException extends RuntimeException {

  /**
   * Maakt de fout.
   *
   * @param message wat er misliep
   * @param cause de oorspronkelijke fout, of null
   */
  public WeatherSourceException(String message, Throwable cause) {
    super(message, cause);
  }
}
