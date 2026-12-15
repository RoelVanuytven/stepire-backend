package be.stepire.weatherservice.exception;

import org.springframework.http.HttpStatus;

/** lat of lon ontbreekt of ligt buiten het bereik. */
public class InvalidLocationException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public InvalidLocationException() {
    super(
        HttpStatus.BAD_REQUEST,
        "VALIDATION_ERROR",
        "lat moet tussen -90 en 90 liggen en lon tussen -180 en 180");
  }
}
