package be.stepire.groupservice.exception;

import org.springframework.http.HttpStatus;

/** Er bestaat al een groep met die naam. */
public class GroupNameTakenException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public GroupNameTakenException() {
    super(HttpStatus.CONFLICT, "GROUP_NAME_TAKEN", "Er bestaat al een groep met deze naam");
  }
}
