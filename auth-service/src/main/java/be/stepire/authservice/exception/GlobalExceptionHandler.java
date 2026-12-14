package be.stepire.authservice.exception;

import be.stepire.authservice.dto.ErrorResponse;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Vertaalt elke fout naar één vaste vorm ({@link ErrorResponse}). */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

  private final Clock clock;

  /**
   * Ongeldige invoer (validatie op een Request-DTO).
   *
   * @param ex de validatiefout
   * @return 400 met de eerste foutmelding
   */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
    String message =
        ex.getBindingResult().getFieldErrors().stream()
            .findFirst()
            .map(error -> error.getField() + ": " + error.getDefaultMessage())
            .orElse("Ongeldige invoer");
    return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
  }

  /**
   * Elke fout die we niet voorzien hadden. De details gaan naar de log, niet naar de gebruiker.
   *
   * @param ex de onverwachte fout
   * @return 500 met een algemene melding
   */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
    log.error("Onverwachte fout", ex);
    return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Er ging iets mis");
  }

  private ResponseEntity<ErrorResponse> build(HttpStatus status, String code, String message) {
    ErrorResponse body =
        ErrorResponse.builder()
            .status(status.value())
            .code(code)
            .message(message)
            .time(clock.instant())
            .build();
    return ResponseEntity.status(status).body(body);
  }
}
