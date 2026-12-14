package be.stepire.authservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Het e-mailadres of het wachtwoord klopt niet (401). We zeggen bewust niet welk van de twee fout
 * is: anders kan iemand raden welke e-mailadressen een account hebben.
 */
public class InvalidCredentialsException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public InvalidCredentialsException() {
    super(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "E-mailadres of wachtwoord klopt niet");
  }
}
