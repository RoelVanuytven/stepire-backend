package be.stepire.mapservice.exception;

import org.springframework.http.HttpStatus;

/** Dit voorstel bestaat niet (SUGGESTION_NOT_FOUND). */
public class SuggestionNotFoundException extends StepireException {

  /** Maakt de fout. */
  public SuggestionNotFoundException() {
    super(HttpStatus.NOT_FOUND, "SUGGESTION_NOT_FOUND", "Dit voorstel bestaat niet");
  }
}
