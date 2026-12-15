package be.stepire.scoreservice.repository;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.stereotype.Repository;

/**
 * Leest en schrijft de rankings in Redis. Elke ranking is een <em>sorted set</em>: per speler één
 * getal (rijk of punten), en Redis houdt de spelers gesorteerd van groot naar klein.
 *
 * <p>Redis is hier een snelle kopie: MySQL blijft de bron. Daarom mag Redis leeg zijn of een
 * sleutel verliezen; de service bouwt ze dan opnieuw op.
 */
@Repository
@RequiredArgsConstructor
public class RankingRepository {

  private final StringRedisTemplate redis;

  /**
   * Bestaat deze ranking in Redis?
   *
   * @param key sleutel van de sorted set
   * @return true als ze er staat
   */
  public boolean exists(String key) {
    return Boolean.TRUE.equals(redis.hasKey(key));
  }

  /**
   * Vervangt een ranking in één keer. De nieuwe waarden komen eerst in een tijdelijke sleutel, die
   * daarna hernoemd wordt (RENAME is atomair): wie de ranking intussen leest, ziet nooit een halve
   * lijst. Een lege ranking wordt gewist.
   *
   * @param key sleutel van de sorted set
   * @param totals per speler zijn totaal
   * @param timeToLive hoe lang de ranking hoogstens blijft staan
   */
  public void replace(String key, Map<String, Long> totals, Duration timeToLive) {
    if (totals.isEmpty()) {
      redis.delete(key);
      return;
    }
    String temporary = key + ":nieuw:" + UUID.randomUUID();
    Set<TypedTuple<String>> tuples =
        totals.entrySet().stream()
            .map(entry -> TypedTuple.of(entry.getKey(), entry.getValue().doubleValue()))
            .collect(Collectors.toSet());
    redis.opsForZSet().add(temporary, tuples);
    redis.rename(temporary, key);
    redis.expire(key, timeToLive);
  }

  /**
   * Leest een volledige ranking, het grootste totaal eerst (ZREVRANGE ... WITHSCORES).
   *
   * @param key sleutel van de sorted set
   * @return per speler zijn totaal, in de volgorde van Redis; leeg als de ranking niet bestaat
   */
  public Map<String, Long> readDescending(String key) {
    Set<TypedTuple<String>> tuples = redis.opsForZSet().reverseRangeWithScores(key, 0, -1);
    Map<String, Long> result = new LinkedHashMap<>();
    if (tuples != null) {
      tuples.forEach(tuple -> result.put(tuple.getValue(), Math.round(tuple.getScore())));
    }
    return result;
  }
}
