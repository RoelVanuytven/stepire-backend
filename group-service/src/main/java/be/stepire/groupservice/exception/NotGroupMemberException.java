package be.stepire.groupservice.exception;

import org.springframework.http.HttpStatus;

/** Enkel leden van de groep kunnen een groepswandeling starten. */
public class NotGroupMemberException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public NotGroupMemberException() {
    super(
        HttpStatus.FORBIDDEN,
        "NOT_GROUP_MEMBER",
        "Enkel leden van de groep kunnen een groepswandeling starten");
  }
}
