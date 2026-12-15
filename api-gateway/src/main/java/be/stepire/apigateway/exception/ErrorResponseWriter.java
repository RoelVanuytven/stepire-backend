package be.stepire.apigateway.exception;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Schrijft een fout van de gateway zelf in dezelfde vaste vorm als de fouten van de services:
 * {@code {"status", "code", "message", "time"}}. Zo kent de app maar één soort foutmelding.
 *
 * <p>Gebruikt voor 401 (geen of ongeldig token) en 429 (te veel verzoeken).
 */
@Component
public class ErrorResponseWriter {

  private static final String BODY =
      "{\"status\":%d,\"code\":\"%s\",\"message\":\"%s\",\"time\":\"%s\"}";

  private final Clock clock;

  /** Gebruikt de systeemklok in UTC. */
  public ErrorResponseWriter() {
    this(Clock.systemUTC());
  }

  /**
   * Voor tests: met een vaste klok.
   *
   * @param clock de klok voor het tijdstip in het antwoord
   */
  ErrorResponseWriter(Clock clock) {
    this.clock = clock;
  }

  /**
   * Zet de status en schrijft de fout als JSON. De headers die al op het antwoord staan (bv. die
   * van de rate limiter) blijven behouden.
   *
   * @param exchange het verzoek en antwoord
   * @param status de HTTP-status
   * @param code de vaste foutcode, bv. {@code TOO_MANY_REQUESTS}
   * @param message de uitleg voor de speler (geen aanhalingstekens)
   * @return klaar als het antwoord geschreven is
   */
  public Mono<Void> write(
      ServerWebExchange exchange, HttpStatus status, String code, String message) {
    ServerHttpResponse response = exchange.getResponse();
    response.setStatusCode(status);
    response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
    String json = BODY.formatted(status.value(), code, message, clock.instant());
    DataBuffer buffer = response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
    return response.writeWith(Mono.just(buffer));
  }
}
