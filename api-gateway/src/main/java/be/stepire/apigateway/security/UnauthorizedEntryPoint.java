package be.stepire.apigateway.security;

import be.stepire.apigateway.exception.ErrorResponseWriter;
import org.springframework.http.HttpStatus;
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

  private final ErrorResponseWriter writer;

  /**
   * Maakt het antwoord bij 401.
   *
   * @param writer schrijft de fout in de vaste vorm
   */
  public UnauthorizedEntryPoint(ErrorResponseWriter writer) {
    this.writer = writer;
  }

  @Override
  public Mono<Void> commence(ServerWebExchange exchange, AuthenticationException ex) {
    return writer.write(exchange, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Log eerst in");
  }
}
