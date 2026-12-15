package be.stepire.walkservice.service;

import be.stepire.walkservice.dto.PresenceResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Vraagt de aanwezigheid bij een groepswandeling aan de group-service. Antwoordt die niet, dan is
 * er geen groepsbonus: de wandeling gaat altijd door.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GroupClient {

  private final RestClient groupRestClient;

  /**
   * Hoeveel aanwezigen en welke groepsbonus.
   *
   * @param groupWalkId de groepswandeling
   * @param playerId de speler
   * @return de aanwezigheid; alleen en x1 bij een fout
   */
  public PresenceResponse presence(String groupWalkId, String playerId) {
    try {
      PresenceResponse response =
          groupRestClient
              .get()
              .uri(
                  "/api/internal/group-walks/{id}/presence?playerId={player}",
                  groupWalkId,
                  playerId)
              .retrieve()
              .body(PresenceResponse.class);
      return response == null ? PresenceResponse.ALONE : response;
    } catch (RestClientException ex) {
      log.warn("Groepsbonus niet beschikbaar, dus geen bonus: {}", ex.getMessage());
      return PresenceResponse.ALONE;
    }
  }
}
