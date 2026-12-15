package be.stepire.groupservice.exception;

import org.springframework.http.HttpStatus;

/** De score-service antwoordt niet (nodig voor de ranking van de verenigingen). */
public class ScoreUnavailableException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public ScoreUnavailableException() {
    super(
        HttpStatus.SERVICE_UNAVAILABLE,
        "SCORE_UNAVAILABLE",
        "De punten zijn even niet bereikbaar. Probeer het straks opnieuw.");
  }
}
