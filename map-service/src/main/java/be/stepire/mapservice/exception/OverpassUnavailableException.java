package be.stepire.mapservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Geen enkele Overpass-server gaf een bruikbaar antwoord. Het inladen probeert het later opnieuw.
 */
public class OverpassUnavailableException extends StepireException {

  /**
   * Maakt de fout.
   *
   * @param message welke servers geprobeerd zijn en wat er misliep
   */
  public OverpassUnavailableException(String message) {
    super(HttpStatus.SERVICE_UNAVAILABLE, "OVERPASS_UNAVAILABLE", message);
  }
}
