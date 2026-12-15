package be.stepire.weatherservice.exception;

import org.springframework.http.HttpStatus;

/** Er is even geen radarbeeld (LibreWXR antwoordt niet). */
public class RadarUnavailableException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public RadarUnavailableException() {
    super(
        HttpStatus.SERVICE_UNAVAILABLE,
        "RADAR_UNAVAILABLE",
        "Het radarbeeld is even niet beschikbaar");
  }
}
