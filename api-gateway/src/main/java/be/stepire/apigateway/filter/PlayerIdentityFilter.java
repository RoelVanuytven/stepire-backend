package be.stepire.apigateway.filter;

import java.security.Principal;
import java.util.Optional;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Geeft de identiteit van de speler door aan de services, in de header {@code X-Player-Id}.
 *
 * <p>De services controleren zelf geen tokens: ze vertrouwen deze header. Daarom gooit dit filter
 * een {@code X-Player-Id} die van buiten komt altijd weg, en zet het de header enkel als de gateway
 * het token goedgekeurd heeft. De waarde is de {@code sub} uit het token (de playerId).
 */
@Component
public class PlayerIdentityFilter implements GlobalFilter, Ordered {

  /** Header waarin de sleutel van de ingelogde speler naar de services gaat. */
  public static final String PLAYER_ID_HEADER = "X-Player-Id";

  @Override
  public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
    return exchange
        .getPrincipal()
        .map(PlayerIdentityFilter::playerIdOf)
        .defaultIfEmpty(Optional.empty())
        .flatMap(playerId -> chain.filter(withIdentity(exchange, playerId)));
  }

  /** Vroeg in de keten, zodat de header klaar is voor het verzoek doorgestuurd wordt. */
  @Override
  public int getOrder() {
    return Ordered.HIGHEST_PRECEDENCE + 10;
  }

  private static Optional<String> playerIdOf(Principal principal) {
    if (principal instanceof JwtAuthenticationToken token) {
      return Optional.ofNullable(token.getToken().getSubject());
    }
    return Optional.empty();
  }

  private static ServerWebExchange withIdentity(
      ServerWebExchange exchange, Optional<String> playerId) {
    ServerHttpRequest request =
        exchange
            .getRequest()
            .mutate()
            .headers(headers -> {
              headers.remove(PLAYER_ID_HEADER);
              playerId.ifPresent(id -> headers.set(PLAYER_ID_HEADER, id));
            })
            .build();
    return exchange.mutate().request(request).build();
  }
}
