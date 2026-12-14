package be.stepire.walkservice.service;

import be.stepire.walkservice.dto.ScoreWalkRequest;
import be.stepire.walkservice.dto.ScoreWalkResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Vraagt de score-service om de punten van een wandeling te berekenen. Een fout (service plat, te
 * lang gewacht) geeft {@link RestClientException}; de aanroeper beslist wat er dan gebeurt.
 */
@Component
@RequiredArgsConstructor
public class ScoreClient {

  private final RestClient scoreRestClient;

  /**
   * Stuurt de wandeling naar de score-service.
   *
   * @param request de wandeling
   * @return de punten, de afstand die meetelt en de straten
   * @throws RestClientException als de score-service geen bruikbaar antwoord geeft
   */
  public ScoreWalkResponse score(ScoreWalkRequest request) {
    ScoreWalkResponse response =
        scoreRestClient
            .post()
            .uri("/api/internal/scores/walks")
            .contentType(MediaType.APPLICATION_JSON)
            .body(request)
            .retrieve()
            .body(ScoreWalkResponse.class);
    if (response == null) {
      throw new RestClientException("Leeg antwoord van de score-service");
    }
    return response;
  }
}
