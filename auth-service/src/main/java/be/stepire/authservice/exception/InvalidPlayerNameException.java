package be.stepire.authservice.exception;

import org.springframework.http.HttpStatus;

/** De spelersnaam is niet toegelaten, bv. omdat er een scheldwoord in zit (400). */
public class InvalidPlayerNameException extends StepireException {

  /**
   * Maakt de fout.
   *
   * @param message uitleg voor de gebruiker
   */
  public InvalidPlayerNameException(String message) {
    super(HttpStatus.BAD_REQUEST, "INVALID_PLAYER_NAME", message);
  }
}
