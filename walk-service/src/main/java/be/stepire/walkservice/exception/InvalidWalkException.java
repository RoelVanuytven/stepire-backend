package be.stepire.walkservice.exception;

import org.springframework.http.HttpStatus;

/** De wandeling kan niet: einde voor het begin, of langer dan 12 uur. */
public class InvalidWalkException extends StepireException {

  /**
   * Maakt de fout.
   *
   * @param message wat er niet klopt
   */
  public InvalidWalkException(String message) {
    super(HttpStatus.BAD_REQUEST, "INVALID_WALK", message);
  }
}
