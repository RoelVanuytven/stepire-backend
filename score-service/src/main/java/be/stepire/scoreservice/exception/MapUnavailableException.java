package be.stepire.scoreservice.exception;

import org.springframework.http.HttpStatus;

/**
 * De map-service gaf geen straten. Zonder straten kunnen we geen punten berekenen: de walk-service
 * bewaart de wandeling dan als PENDING en probeert later opnieuw.
 */
public class MapUnavailableException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public MapUnavailableException() {
    super(
        HttpStatus.SERVICE_UNAVAILABLE, "MAP_UNAVAILABLE", "De straten zijn even niet bereikbaar");
  }
}
