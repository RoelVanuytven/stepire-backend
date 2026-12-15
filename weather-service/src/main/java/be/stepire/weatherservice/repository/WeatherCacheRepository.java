package be.stepire.weatherservice.repository;

import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

/**
 * De cache van de weerbronnen in Redis: radarbeelden, tegels en voorspellingen. Elke sleutel
 * vervalt vanzelf.
 *
 * <p>De cache is een hulp, geen noodzaak: is Redis onbereikbaar, dan gedraagt ze zich als een lege
 * cache en vragen we alles rechtstreeks aan de bron.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class WeatherCacheRepository {

  private final StringRedisTemplate redis;

  /**
   * Leest een waarde.
   *
   * @param key de sleutel, bv. {@code weather:met:51.17:5.17}
   * @return de waarde, of leeg als ze er niet (meer) is of Redis niet antwoordt
   */
  public Optional<String> get(String key) {
    try {
      return Optional.ofNullable(redis.opsForValue().get(key));
    } catch (DataAccessException ex) {
      log.debug("Cache niet bereikbaar: {}", ex.getMessage());
      return Optional.empty();
    }
  }

  /**
   * Bewaart een waarde voor een tijd.
   *
   * @param key de sleutel
   * @param value de waarde
   * @param timeToLive hoe lang ze blijft staan
   */
  public void put(String key, String value, Duration timeToLive) {
    try {
      redis.opsForValue().set(key, value, timeToLive);
    } catch (DataAccessException ex) {
      log.debug("Cache niet bereikbaar: {}", ex.getMessage());
    }
  }
}
