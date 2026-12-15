package be.stepire.mapservice.exception;

import org.springframework.http.HttpStatus;

/** Deze straat bestaat niet (STREET_NOT_FOUND). */
public class StreetNotFoundException extends StepireException {

  /** Maakt de fout. */
  public StreetNotFoundException() {
    super(HttpStatus.NOT_FOUND, "STREET_NOT_FOUND", "Deze straat bestaat niet");
  }
}
