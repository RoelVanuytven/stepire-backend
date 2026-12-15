package be.stepire.scoreservice.exception;

import org.springframework.http.HttpStatus;

/**
 * De kaart van het gebied is nog niet volledig: een gemeente staat nog in de wachtrij van de
 * map-service (sinds 0.17.0, heel België). Nu rekenen zou 0 punten geven voor straten die nog
 * komen. De walk-service houdt de wandeling dan PENDING en probeert het later opnieuw; de
 * map-service zet die gemeente intussen vooraan in de rij.
 */
public class MapNotReadyException extends StepireException {

  /** Code in het antwoord, zodat de walk-service dit van een storing kan onderscheiden. */
  public static final String CODE = "MAP_NOT_READY";

  /** Maakt de fout met de vaste melding. */
  public MapNotReadyException() {
    super(
        HttpStatus.SERVICE_UNAVAILABLE,
        CODE,
        "De kaart van deze buurt wordt nog ingeladen; de punten volgen later");
  }
}
