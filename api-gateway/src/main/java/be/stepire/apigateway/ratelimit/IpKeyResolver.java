package be.stepire.apigateway.ratelimit;

import java.net.InetSocketAddress;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Sleutel voor de snelheidsgrens per IP-adres: {@code ip:<adres>}. Voor de open paden (registreren,
 * inloggen, status), waar nog geen speler bekend is.
 *
 * <p>Op de server staat Caddy vóór de gateway. Caddy zet het echte adres van de bezoeker in {@code
 * X-Forwarded-For} (en overschrijft wat een bezoeker daar zelf invult). Door {@code
 * server.forward-headers-strategy: framework} neemt de gateway dat adres over als {@code
 * getRemoteAddress()}. Zonder Caddy (lokaal) is het gewoon het adres van wie verbindt.
 */
@Component("ipKeyResolver")
public class IpKeyResolver implements KeyResolver {

  @Override
  public Mono<String> resolve(ServerWebExchange exchange) {
    InetSocketAddress address = exchange.getRequest().getRemoteAddress();
    if (address == null) {
      return Mono.just("ip:onbekend");
    }
    return Mono.just("ip:" + address.getHostString());
  }
}
