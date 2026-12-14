package be.stepire.mapservice.exception;

import org.springframework.http.HttpStatus;

/** De parameter {@code bbox} ontbreekt of is geen geldige rechthoek. */
public class InvalidBboxException extends StepireException {

  /**
   * Maakt de fout.
   *
   * @param message wat er mis is met de rechthoek
   */
  public InvalidBboxException(String message) {
    super(HttpStatus.BAD_REQUEST, "INVALID_BBOX", message);
  }
}
