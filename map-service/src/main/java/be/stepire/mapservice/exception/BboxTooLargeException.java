package be.stepire.mapservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Het gevraagde gebied is te groot. De app vraagt de kaart in kleine vakken op; zo blijft elk
 * antwoord klein en kan niemand in één keer alle straten opvragen.
 */
public class BboxTooLargeException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public BboxTooLargeException() {
    super(HttpStatus.BAD_REQUEST, "BBOX_TOO_LARGE", "Het gevraagde gebied is te groot");
  }
}
