package be.stepire.groupservice.exception;

import org.springframework.http.HttpStatus;

/** De eigenaar kan niet vertrekken: zonder eigenaar kan niemand de groep nog beheren. */
public class OwnerCannotLeaveException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public OwnerCannotLeaveException() {
    super(
        HttpStatus.CONFLICT,
        "OWNER_CANNOT_LEAVE",
        "De eigenaar kan de groep niet verlaten; verwijder ze of laat ze bestaan");
  }
}
