package be.stepire.weatherservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Basis voor al onze eigen fouten. Elke fout kent haar HTTP-status en een vaste code, zodat de
 * {@link GlobalExceptionHandler} ze allemaal op dezelfde manier kan vertalen.
 */
@Getter
public abstract class StepireException extends RuntimeException {

  private final HttpStatus status;
  private final String code;

  /**
   * Maakt een fout.
   *
   * @param status HTTP-status voor het antwoord
   * @param code korte, vaste foutcode voor de app
   * @param message uitleg voor de gebruiker
   */
  protected StepireException(HttpStatus status, String code, String message) {
    super(message);
    this.status = status;
    this.code = code;
  }
}
