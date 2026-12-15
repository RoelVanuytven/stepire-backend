package be.stepire.apigateway.config;

import be.stepire.apigateway.config.RateLimitProperties.Limit;
import be.stepire.apigateway.ratelimit.SharedRedisRateLimiter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * De twee snelheidsgrenzen (rate limiters) van de gateway. Beide bewaren hun tellers in de
 * bestaande Redis, zodat de grens ook klopt als er later meer dan één gateway draait. Elke grens
 * geldt over alle routes samen ({@link SharedRedisRateLimiter}).
 *
 * <p>Welke route welke grens gebruikt, staat in application.yml bij de filter {@code
 * RequestRateLimiter} van elke route ({@code rate-limiter} en {@code key-resolver}).
 *
 * <p>Valt Redis uit, dan laat de gateway alles door (en schrijft ze een fout in het log): liever
 * even geen grens dan een spel dat niet meer werkt.
 */
@Configuration
@EnableConfigurationProperties(RateLimitProperties.class)
public class RateLimitConfig {

  /**
   * Grens per ingelogde speler. {@code @Primary}: dit is ook de standaard als een route geen {@code
   * rate-limiter} opgeeft.
   *
   * @param properties de grenzen uit application.yml
   * @return de rate limiter voor spelers
   */
  @Bean
  @Primary
  public RedisRateLimiter playerRateLimiter(RateLimitProperties properties) {
    return limiter("player", properties.player());
  }

  /**
   * Strengere grens per IP-adres voor de open paden: daar kan iedereen aankloppen, ook wie
   * wachtwoorden probeert te raden.
   *
   * @param properties de grenzen uit application.yml
   * @return de rate limiter voor de open paden
   */
  @Bean
  public RedisRateLimiter openRateLimiter(RateLimitProperties properties) {
    return limiter("open", properties.open());
  }

  private static RedisRateLimiter limiter(String bucket, Limit limit) {
    return new SharedRedisRateLimiter(
        bucket, limit.replenishRate(), limit.burstCapacity(), limit.requestedTokens());
  }
}
