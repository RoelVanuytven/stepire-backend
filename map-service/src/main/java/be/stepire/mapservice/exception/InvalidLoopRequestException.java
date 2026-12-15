package be.stepire.mapservice.exception;

import org.springframework.http.HttpStatus;

/** lat, lon, km of minPoints van de lusplanner ontbreekt, ligt buiten het bereik of botst. */
public class InvalidLoopRequestException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public InvalidLoopRequestException() {
    super(
        HttpStatus.BAD_REQUEST,
        "VALIDATION_ERROR",
        "lat en lon zijn verplicht; km ligt tussen 0,5 en 15 of minPoints tussen 10 en 3000"
            + " (niet allebei)");
  }
}
