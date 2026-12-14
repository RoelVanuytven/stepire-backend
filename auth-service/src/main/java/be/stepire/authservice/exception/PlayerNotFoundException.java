package be.stepire.authservice.exception;

import org.springframework.http.HttpStatus;

/**
 * Het token is geldig, maar het account bestaat niet meer (bv. verwijderd op een ander toestel). We
 * antwoorden met 401, zodat de app de speler uitlogt.
 */
public class PlayerNotFoundException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public PlayerNotFoundException() {
    super(HttpStatus.UNAUTHORIZED, "ACCOUNT_NOT_FOUND", "Dit account bestaat niet meer");
  }
}
