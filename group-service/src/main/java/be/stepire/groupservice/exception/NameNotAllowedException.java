package be.stepire.groupservice.exception;

import org.springframework.http.HttpStatus;

/** De groepsnaam bevat een woord uit de scheldwoordenlijst. */
public class NameNotAllowedException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public NameNotAllowedException() {
    super(HttpStatus.BAD_REQUEST, "NAME_NOT_ALLOWED", "Deze groepsnaam is niet toegelaten");
  }
}
