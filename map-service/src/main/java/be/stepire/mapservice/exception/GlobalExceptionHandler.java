package be.stepire.mapservice.exception;

import be.stepire.mapservice.dto.ErrorResponse;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Vertaalt elke fout naar één vaste vorm ({@link ErrorResponse}). */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

  private final Clock clock;

  /**
   * Onze eigen fouten: elke {@link StepireException} kent zelf haar status en code.
   *
   * @param ex de fout uit de servicelaag
   * @return het antwoord met de status van de fout
   */
  @ExceptionHandler(StepireException.class)
  public ResponseEntity<ErrorResponse> handleStepire(StepireException ex) {
    return build(ex.getStatus(), ex.getCode(), ex.getMessage());
  }

  /**
   * Een veld in de JSON klopt niet (bv. een te korte naam in een voorstel).
   *
   * @param ex de fout van de validatie
   * @return 400 met het eerste veld dat niet klopt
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
   * Het verzoek bevat geen leesbare JSON.
   *
   * @param ex de fout van Spring
   * @return 400
   */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
    return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Ongeldige JSON");
  }

  /**
   * Een verplichte parameter ontbreekt (bij ons: {@code bbox}).
   *
   * @param ex de fout van Spring
   * @return 400
   */
  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ResponseEntity<ErrorResponse> handleMissingParameter(
      MissingServletRequestParameterException ex) {
    return build(
        HttpStatus.BAD_REQUEST,
        "INVALID_BBOX",
        "De parameter " + ex.getParameterName() + " ontbreekt");
  }

  /**
   * Een parameter is geen geldig getal (bv. {@code km=abc}).
   *
   * @param ex de fout van Spring
   * @return 400
   */
  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
    return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", ex.getName() + ": geen geldig getal");
  }

  /**
   * De header met de speler ontbreekt: het verzoek kwam niet langs de gateway.
   *
   * @param ex de fout van Spring
   * @return 401
   */
  @ExceptionHandler(MissingRequestHeaderException.class)
  public ResponseEntity<ErrorResponse> handleMissingHeader(MissingRequestHeaderException ex) {
    return build(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Je bent niet ingelogd");
  }

  /**
   * Onbekend pad.
   *
   * @param ex de fout van Spring
   * @return 404
   */
  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<ErrorResponse> handleNotFound(NoResourceFoundException ex) {
    return build(HttpStatus.NOT_FOUND, "NOT_FOUND", "Dit adres bestaat niet");
  }

  /**
   * Bestaand pad, maar met een methode die het niet kent (bv. POST op /streets).
   *
   * @param ex de fout van Spring
   * @return 405
   */
  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<ErrorResponse> handleMethod(HttpRequestMethodNotSupportedException ex) {
    return build(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", "Methode niet toegelaten");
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
