package be.stepire.groupservice.exception;

import org.springframework.http.HttpStatus;

/** Onbekend type: kies month of empire. */
public class InvalidRankingException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public InvalidRankingException() {
    super(HttpStatus.BAD_REQUEST, "INVALID_RANKING", "Onbekend type: kies month of empire");
  }
}
