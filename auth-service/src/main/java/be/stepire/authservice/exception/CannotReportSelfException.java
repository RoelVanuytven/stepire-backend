package be.stepire.authservice.exception;

import org.springframework.http.HttpStatus;

/** Je kan je eigen naam niet melden. */
public class CannotReportSelfException extends StepireException {

  /** Maakt de fout met de vaste melding. */
  public CannotReportSelfException() {
    super(HttpStatus.BAD_REQUEST, "CANNOT_REPORT_SELF", "Je eigen naam melden kan niet");
  }
}
