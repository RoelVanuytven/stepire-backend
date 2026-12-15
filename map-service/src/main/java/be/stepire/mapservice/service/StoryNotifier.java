package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.StoryDecisionNotice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Zegt de score-service dat een voorstel goed- of afgekeurd is: die maakt de melding en telt de
 * badge Geschiedschrijver. Lukt dat niet, dan blijft de beslissing gewoon staan.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StoryNotifier {

  private final RestClient scoreRestClient;

  /**
   * Meldt de beslissing.
   *
   * @param playerId wie het voorstel deed
   * @param notice de beslissing
   */
  public void decided(String playerId, StoryDecisionNotice notice) {
    try {
      scoreRestClient
          .post()
          .uri("/api/internal/players/{playerId}/story-decisions", playerId)
          .contentType(MediaType.APPLICATION_JSON)
          .body(notice)
          .retrieve()
          .toBodilessEntity();
    } catch (RestClientException ex) {
      log.warn("Beslissing over voorstel niet gemeld aan de score-service: {}", ex.getMessage());
    }
  }
}
