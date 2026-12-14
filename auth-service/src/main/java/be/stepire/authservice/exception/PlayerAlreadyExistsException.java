package be.stepire.authservice.exception;

import org.springframework.http.HttpStatus;

/** De spelersnaam of het e-mailadres is al in gebruik (409). */
public class PlayerAlreadyExistsException extends StepireException {

  /**
   * Maakt de fout.
   *
   * @param message uitleg voor de gebruiker
   */
  public PlayerAlreadyExistsException(String message) {
    super(HttpStatus.CONFLICT, "PLAYER_ALREADY_EXISTS", message);
  }
}
