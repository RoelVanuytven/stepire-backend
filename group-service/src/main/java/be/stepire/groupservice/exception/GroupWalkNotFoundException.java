package be.stepire.groupservice.exception;

import org.springframework.http.HttpStatus;

/** Geen lopende groepswandeling gevonden. */
public class GroupWalkNotFoundException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public GroupWalkNotFoundException() {
    super(HttpStatus.NOT_FOUND, "GROUP_WALK_NOT_FOUND", "Geen lopende groepswandeling gevonden");
  }
}
