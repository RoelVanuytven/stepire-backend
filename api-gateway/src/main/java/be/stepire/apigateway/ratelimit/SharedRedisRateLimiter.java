package be.stepire.apigateway.ratelimit;

import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import reactor.core.publisher.Mono;

/**
 * Een {@link RedisRateLimiter} met één emmer per sleutel over alle routes heen.
 *
 * <p>Standaard maakt Spring Cloud Gateway een aparte emmer per route en per sleutel: een speler zou
 * dan 10 verzoeken per seconde op {@code /walks} krijgen en nog eens 10 op {@code /map}, enz. Deze
 * klasse geeft altijd dezelfde naam ({@code bucket}) door in plaats van de route, zodat alle
 * verzoeken van één speler (of één IP-adres) uit dezelfde emmer komen. De grens zelf staat in de
 * standaardinstellingen (constructor), niet per route.
 */
public class SharedRedisRateLimiter extends RedisRateLimiter {

  private final String bucket;

  /**
   * Maakt de rate limiter.
   *
   * @param bucket vaste naam van de emmer, bv. {@code player} of {@code open}
   * @param replenishRate tokens die er per seconde bijkomen
   * @param burstCapacity hoeveel tokens er hoogstens klaarstaan
   * @param requestedTokens wat één verzoek kost
   */
  public SharedRedisRateLimiter(
      String bucket, int replenishRate, long burstCapacity, int requestedTokens) {
    super(replenishRate, burstCapacity, requestedTokens);
    this.bucket = bucket;
  }

  /**
   * Zelfde als {@link RedisRateLimiter#isAllowed}, maar met de vaste emmer in plaats van de route.
   *
   * @param routeId de route (niet gebruikt)
   * @param id de sleutel, bv. {@code player:<playerId>}
   * @return mag het verzoek door, en hoeveel tokens zijn er nog
   */
  @Override
  public Mono<Response> isAllowed(String routeId, String id) {
    return super.isAllowed(bucket, id);
  }
}
