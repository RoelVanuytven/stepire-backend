package be.stepire.mapservice.exception;

import org.springframework.http.HttpStatus;

/** Over dit voorstel is al beslist (SUGGESTION_DECIDED). */
public class SuggestionDecidedException extends StepireException {

  /** Maakt de fout. */
  public SuggestionDecidedException() {
    super(HttpStatus.CONFLICT, "SUGGESTION_DECIDED", "Over dit voorstel is al beslist");
  }
}
