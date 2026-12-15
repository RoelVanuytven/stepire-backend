package be.stepire.apigateway.ratelimit;

import be.stepire.apigateway.filter.PlayerIdentityFilter;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Sleutel voor de snelheidsgrens per speler: {@code player:<playerId>}.
 *
 * <p>De playerId komt uit de header {@code X-Player-Id}. Die zet de gateway zelf, in {@link
 * PlayerIdentityFilter}, nadat ze het token goedgekeurd heeft; een header van buiten gooit dat
 * filter weg. Het filter draait vóór de rate limiter, dus de waarde is altijd te vertrouwen.
 *
 * <p>Zonder speler (zou op een beveiligd pad niet mogen gebeuren) telt het IP-adres, zodat er nooit
 * een verzoek zonder grens doorgaat.
 */
@Primary
@Component("playerKeyResolver")
public class PlayerKeyResolver implements KeyResolver {

  private final IpKeyResolver ipKeyResolver;

  /**
   * Maakt de sleutelmaker.
   *
   * @param ipKeyResolver reserve als er geen speler is
   */
  public PlayerKeyResolver(IpKeyResolver ipKeyResolver) {
    this.ipKeyResolver = ipKeyResolver;
  }

  @Override
  public Mono<String> resolve(ServerWebExchange exchange) {
    String playerId =
        exchange.getRequest().getHeaders().getFirst(PlayerIdentityFilter.PLAYER_ID_HEADER);
    if (playerId == null || playerId.isBlank()) {
      return ipKeyResolver.resolve(exchange);
    }
    return Mono.just("player:" + playerId);
  }
}
