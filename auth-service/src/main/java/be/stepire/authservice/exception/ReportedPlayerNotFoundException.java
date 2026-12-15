package be.stepire.authservice.exception;

import org.springframework.http.HttpStatus;

/** De gemelde spelersnaam bestaat niet (meer). */
public class ReportedPlayerNotFoundException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public ReportedPlayerNotFoundException() {
    super(HttpStatus.NOT_FOUND, "PLAYER_NOT_FOUND", "Deze speler bestaat niet (meer)");
  }
}
