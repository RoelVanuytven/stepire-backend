package be.stepire.authservice.service;

import be.stepire.authservice.dto.PlayerTotals;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Praat met de score-, walk-, group- en map-service over de spelgegevens van een speler: zijn rijk
 * en punten, en alles wissen als zijn account verwijderd wordt.
 *
 * <p>Een andere service die niet antwoordt, mag het profiel niet breken: dan tonen we 0, en bij het
 * wissen schrijven we een waarschuwing in de log.
 */
@Slf4j
@Component
public class GameDataClient {

  private final RestClient scoreRestClient;
  private final RestClient walkRestClient;
  private final RestClient groupRestClient;
  private final RestClient mapRestClient;

  /**
   * Maakt de client.
   *
   * @param scoreRestClient client naar de score-service
   * @param walkRestClient client naar de walk-service
   * @param groupRestClient client naar de group-service
   * @param mapRestClient client naar de map-service
   */
  public GameDataClient(
      @Qualifier("scoreRestClient") RestClient scoreRestClient,
      @Qualifier("walkRestClient") RestClient walkRestClient,
      @Qualifier("groupRestClient") RestClient groupRestClient,
      @Qualifier("mapRestClient") RestClient mapRestClient) {
    this.scoreRestClient = scoreRestClient;
    this.walkRestClient = walkRestClient;
    this.groupRestClient = groupRestClient;
    this.mapRestClient = mapRestClient;
  }

  /**
   * Rijk en punten van een speler.
   *
   * @param playerId de speler
   * @return zijn totalen, of 0 als de score-service niet antwoordt
   */
  public PlayerTotals totalsOf(String playerId) {
    try {
      PlayerTotals totals =
          scoreRestClient
              .get()
              .uri("/api/internal/players/{id}/totals", playerId)
              .retrieve()
              .body(PlayerTotals.class);
      return totals == null ? PlayerTotals.NONE : totals;
    } catch (RestClientException ex) {
      log.warn("Totalen van {} niet beschikbaar: {}", playerId, ex.getMessage());
      return PlayerTotals.NONE;
    }
  }

  /**
   * Wist de wandelingen, de punten, de groepen en de voorstellen voor straatverhalen van een
   * speler.
   *
   * @param playerId de speler
   */
  public void deleteAllOf(String playerId) {
    delete(walkRestClient, "/api/internal/players/{id}/walks", playerId);
    delete(scoreRestClient, "/api/internal/players/{id}/scores", playerId);
    delete(groupRestClient, "/api/internal/players/{id}/groups", playerId);
    delete(mapRestClient, "/api/internal/players/{id}/story-suggestions", playerId);
  }

  private void delete(RestClient client, String uri, String playerId) {
    try {
      client.delete().uri(uri, playerId).retrieve().toBodilessEntity();
    } catch (RestClientException ex) {
      log.warn("Wissen via {} mislukt voor {}: {}", uri, playerId, ex.getMessage());
    }
  }
}
