package be.stepire.groupservice.exception;

import org.springframework.http.HttpStatus;

/** Enkel wie de groepswandeling startte, kan ze afsluiten. */
public class NotGroupWalkHostException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public NotGroupWalkHostException() {
    super(
        HttpStatus.FORBIDDEN,
        "NOT_GROUP_WALK_HOST",
        "Enkel wie de groepswandeling startte, kan ze afsluiten");
  }
}
