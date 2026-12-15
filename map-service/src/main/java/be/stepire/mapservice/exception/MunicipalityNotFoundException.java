package be.stepire.mapservice.exception;

import org.springframework.http.HttpStatus;

/** De gemeente bestaat niet of is nog niet ingeladen. */
public class MunicipalityNotFoundException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public MunicipalityNotFoundException() {
    super(HttpStatus.NOT_FOUND, "MUNICIPALITY_NOT_FOUND", "Deze gemeente is (nog) niet ingeladen");
  }
}
