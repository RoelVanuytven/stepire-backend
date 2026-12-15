package be.stepire.walkservice.service;

import be.stepire.walkservice.dto.ScoreWalkRequest;
import be.stepire.walkservice.dto.ScoreWalkResponse;
import be.stepire.walkservice.mapper.WalkMapper;
import be.stepire.walkservice.model.Walk;
import be.stepire.walkservice.model.WalkStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

/**
 * Laat de punten van een wandeling berekenen en zet het resultaat in de wandeling.
 *
 * <p>Lukt het niet (score-service plat of te traag), dan krijgt de wandeling de status PENDING en
 * de ruwe afstand. De wandeling gaat nooit verloren: {@link PendingWalkScorer} probeert later
 * opnieuw. De score-service onthoudt welke wandelingen ze al telde, dus twee keer sturen geeft
 * nooit dubbele punten.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WalkScorer {

  private final ScoreClient scoreClient;
  private final WalkMapper walkMapper;
  private final DistanceCalculator distanceCalculator;

  /**
   * Probeert de punten te laten berekenen. Bewaart niets: dat doet de aanroeper.
   *
   * @param walk de wandeling; krijgt het resultaat of de status PENDING
   * @return true als de punten berekend zijn
   */
  public boolean tryScore(Walk walk) {
    try {
      ScoreWalkResponse result =
          scoreClient.score(
              new ScoreWalkRequest(
                  walk.getWalkId(),
                  walk.getPlayerId(),
                  walk.getStartedAt(),
                  walk.getEndedAt(),
                  walkMapper.toRequests(walk.getPoints()),
                  walk.getWeatherBonus(),
                  walk.getGroupMultiplier()));
      walk.setStatus(WalkStatus.SCORED);
      walk.setDistanceMeters(result.distanceMeters());
      walk.setTotalPoints(result.points());
      walk.setStreets(walkMapper.toStreets(result.streets()));
      walk.setBreakdown(walkMapper.toBreakdown(result.breakdown()));
      return true;
    } catch (RestClientException ex) {
      log.warn("Punten van wandeling {} later opnieuw: {}", walk.getWalkId(), ex.getMessage());
      walk.setStatus(WalkStatus.PENDING);
      walk.setDistanceMeters(distanceCalculator.distanceMeters(walk.getPoints()));
      return false;
    }
  }
}
