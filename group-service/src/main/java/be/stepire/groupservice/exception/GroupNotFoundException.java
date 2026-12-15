package be.stepire.groupservice.exception;

import org.springframework.http.HttpStatus;

/** De groep bestaat niet (of niet meer). */
public class GroupNotFoundException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public GroupNotFoundException() {
    super(HttpStatus.NOT_FOUND, "GROUP_NOT_FOUND", "Deze groep bestaat niet");
  }
}
