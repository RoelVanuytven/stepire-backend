package be.stepire.walkservice.exception;

import org.springframework.http.HttpStatus;

/**
 * De wandeling bestaat niet, of is van iemand anders. In beide gevallen antwoorden we 404: zo
 * verraden we niet dat de wandeling van een andere speler bestaat.
 */
public class WalkNotFoundException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public WalkNotFoundException() {
    super(HttpStatus.NOT_FOUND, "WALK_NOT_FOUND", "Deze wandeling bestaat niet");
  }
}
