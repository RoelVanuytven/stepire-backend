package be.stepire.authservice.exception;

import org.springframework.http.HttpStatus;

/** Een speler jonger dan 13 gaf geen e-mailadres van een ouder op (400). */
public class ParentEmailRequiredException extends StepireException {

  /**
   * Maakt de fout.
   *
   * @param message uitleg voor de gebruiker
   */
  public ParentEmailRequiredException(String message) {
    super(HttpStatus.BAD_REQUEST, "PARENT_EMAIL_REQUIRED", message);
  }
}
