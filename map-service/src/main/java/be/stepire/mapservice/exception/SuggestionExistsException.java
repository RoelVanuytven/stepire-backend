package be.stepire.mapservice.exception;

import org.springframework.http.HttpStatus;

/** Je hebt al een voorstel voor deze straat dat nog wacht op goedkeuring (SUGGESTION_EXISTS). */
public class SuggestionExistsException extends StepireException {

  /** Maakt de fout. */
  public SuggestionExistsException() {
    super(
        HttpStatus.CONFLICT,
        "SUGGESTION_EXISTS",
        "Je hebt al een voorstel voor deze straat dat nog wacht op goedkeuring");
  }
}
