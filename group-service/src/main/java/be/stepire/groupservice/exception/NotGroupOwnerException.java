package be.stepire.groupservice.exception;

import org.springframework.http.HttpStatus;

/** Enkel de eigenaar mag een groep aanpassen of verwijderen. */
public class NotGroupOwnerException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public NotGroupOwnerException() {
    super(
        HttpStatus.FORBIDDEN,
        "NOT_GROUP_OWNER",
        "Enkel de eigenaar mag deze groep aanpassen of verwijderen");
  }
}
