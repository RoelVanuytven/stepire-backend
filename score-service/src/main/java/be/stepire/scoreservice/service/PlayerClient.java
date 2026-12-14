package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.PlayerLookupRequest;
import be.stepire.scoreservice.dto.PlayerSummary;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Vraagt naam en kleur van spelers op bij de auth-service, met een kleine cache van één minuut: de
 * kaart vraagt de eigenaars vaak op, en een naam verandert zelden.
 *
 * <p>Antwoordt de auth-service niet, dan geven we wat we nog weten. De kaart toont een straat dan
 * eventueel zonder kleur, maar ze werkt.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlayerClient {

  /** Hoe lang een naam en kleur bewaard blijven. */
  static final Duration CACHE_TIME = Duration.ofMinutes(1);

  private final RestClient authRestClient;
  private final Clock clock;
  private final Map<String, CachedPlayer> cache = new ConcurrentHashMap<>();

  /**
   * Naam en kleur van spelers.
   *
   * @param playerIds de spelers
   * @return per speler zijn gegevens; een onbekende speler ontbreekt
   */
  public Map<String, PlayerSummary> lookup(Collection<String> playerIds) {
    Instant now = clock.instant();
    Map<String, PlayerSummary> found = new HashMap<>();
    List<String> missing =
        playerIds.stream().distinct().filter(id -> !addFresh(id, now, found)).toList();
    if (!missing.isEmpty()) {
      fetch(missing)
          .forEach(player -> {
            cache.put(player.playerId(), new CachedPlayer(player, now));
            found.put(player.playerId(), player);
          });
    }
    return found;
  }

  private boolean addFresh(String playerId, Instant now, Map<String, PlayerSummary> found) {
    CachedPlayer cached = cache.get(playerId);
    if (cached == null || cached.fetchedAt().plus(CACHE_TIME).isBefore(now)) {
      return false;
    }
    found.put(playerId, cached.player());
    return true;
  }

  private List<PlayerSummary> fetch(List<String> playerIds) {
    try {
      PlayerSummary[] result =
          authRestClient
              .post()
              .uri("/api/internal/players/lookup")
              .contentType(MediaType.APPLICATION_JSON)
              .body(new PlayerLookupRequest(playerIds))
              .retrieve()
              .body(PlayerSummary[].class);
      return result == null ? List.of() : List.of(result);
    } catch (RestClientException ex) {
      log.warn("Spelers opvragen mislukt: {}", ex.getMessage());
      return List.of();
    }
  }

  /** Een speler in de cache, met het tijdstip waarop hij opgehaald werd. */
  private record CachedPlayer(PlayerSummary player, Instant fetchedAt) {}
}
