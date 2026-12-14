package be.stepire.apigateway.security;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Antwoord bij een ontbrekend, verlopen of ongeldig token: 401 in dezelfde vaste vorm als de fouten
 * van de services ({@code status, code, message, time}), zodat de app één soort foutmelding moet
 * kennen.
 */
@Component
public class UnauthorizedEntryPoint implements ServerAuthenticationEntryPoint {

  private static final String BODY =
      "{\"status\":401,\"code\":\"UNAUTHORIZED\",\"message\":\"Log eerst in\",\"time\":\"%s\"}";

  private final Clock clock;

  /** Gebruikt de systeemklok in UTC. */
  public UnauthorizedEntryPoint() {
    this(Clock.systemUTC());
  }

  /**
   * Voor tests: met een vaste klok.
   *
   * @param clock de klok voor het tijdstip in het antwoord
   */
  UnauthorizedEntryPoint(Clock clock) {
    this.clock = clock;
  }

  @Override
  public Mono<Void> commence(ServerWebExchange exchange, AuthenticationException ex) {
    ServerHttpResponse response = exchange.getResponse();
    response.setStatusCode(HttpStatus.UNAUTHORIZED);
    response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
    byte[] body = BODY.formatted(clock.instant()).getBytes(StandardCharsets.UTF_8);
    DataBuffer buffer = response.bufferFactory().wrap(body);
    return response.writeWith(Mono.just(buffer));
  }
}
