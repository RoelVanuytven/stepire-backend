package be.stepire.mapservice.exception;

import org.springframework.http.HttpStatus;

/** lat, lon of km van de lusplanner ontbreekt of ligt buiten het bereik. */
public class InvalidLoopRequestException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public InvalidLoopRequestException() {
    super(
        HttpStatus.BAD_REQUEST,
        "VALIDATION_ERROR",
        "lat en lon zijn verplicht; km ligt tussen 1 en 15");
  }
}
