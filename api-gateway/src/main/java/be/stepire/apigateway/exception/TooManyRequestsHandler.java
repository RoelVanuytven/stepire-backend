package be.stepire.apigateway.exception;

import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

/**
 * Geeft een 429 van de rate limiter de vaste foutvorm.
 *
 * <p>De filter {@code RequestRateLimiter} van Spring Cloud Gateway geeft standaard een 429 zonder
 * inhoud. Met {@code throw-on-limit: true} (application.yml) gooit hij in de plaats een {@link
 * HttpClientErrorException} met status 429. Deze handler vangt die op en schrijft {@code
 * TOO_MANY_REQUESTS}. Andere fouten laat hij door naar de standaardafhandeling.
 *
 * <p>{@code @Order(-2)}: vóór de standaardhandler van Spring Boot (-1).
 */
@Component
@Order(-2)
public class TooManyRequestsHandler implements WebExceptionHandler {

  /** De vaste foutcode, ook in openapi.yaml. */
  public static final String CODE = "TOO_MANY_REQUESTS";

  /** De uitleg die de app toont. */
  public static final String MESSAGE = "Te veel verzoeken. Wacht even en probeer opnieuw.";

  private final ErrorResponseWriter writer;

  /**
   * Maakt de handler.
   *
   * @param writer schrijft de fout in de vaste vorm
   */
  public TooManyRequestsHandler(ErrorResponseWriter writer) {
    this.writer = writer;
  }

  @Override
  public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
    if (ex instanceof HttpClientErrorException error
        && error.getStatusCode().value() == HttpStatus.TOO_MANY_REQUESTS.value()
        && !exchange.getResponse().isCommitted()) {
      return writer.write(exchange, HttpStatus.TOO_MANY_REQUESTS, CODE, MESSAGE);
    }
    return Mono.error(ex);
  }
}
