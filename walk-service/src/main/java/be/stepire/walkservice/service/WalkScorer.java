package be.stepire.walkservice.service;

import be.stepire.walkservice.dto.ScoreWalkRequest;
import be.stepire.walkservice.dto.ScoreWalkResponse;
import be.stepire.walkservice.mapper.WalkMapper;
import be.stepire.walkservice.model.Walk;
import be.stepire.walkservice.model.WalkStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;

/**
 * Laat de punten van een wandeling berekenen en zet het resultaat in de wandeling.
 *
 * <p>Lukt het niet (score-service plat of te traag), dan krijgt de wandeling de status PENDING en
 * de ruwe afstand. De wandeling gaat nooit verloren: {@link PendingWalkScorer} probeert later
 * opnieuw. De score-service onthoudt welke wandelingen ze al telde, dus twee keer sturen geeft
 * nooit dubbele punten.
 *
 * <p>Sinds 0.17.0 zegt de score-service MAP_NOT_READY als de kaart van de buurt nog in de wachtrij
 * van de map-service staat. Dan blijft de wandeling ook PENDING, maar de andere wandelingen kunnen
 * gewoon verder ({@link ScoreAttempt}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WalkScorer {

  /** Foutcode van de score-service als de kaart van de buurt nog ingeladen wordt (0.17.0). */
  static final String MAP_NOT_READY = "MAP_NOT_READY";

  private final ScoreClient scoreClient;
  private final WalkMapper walkMapper;
  private final DistanceCalculator distanceCalculator;
  private final WalkCompactor compactor;

  /**
   * Probeert de punten te laten berekenen. Bewaart niets: dat doet de aanroeper.
   *
   * @param walk de wandeling; krijgt het resultaat of de status PENDING
   * @return true als de punten berekend zijn
   */
  public boolean tryScore(Walk walk) {
    return attempt(walk) == ScoreAttempt.SCORED;
  }

  /**
   * Probeert de punten te laten berekenen en zegt waarom het eventueel niet lukte. Bewaart niets.
   *
   * <p>Lukt het, dan worden de ruwe GPS-punten meteen weggegooid en het spoor ingekort (sinds
   * 0.17.0, {@link WalkCompactor}).
   *
   * @param walk de wandeling; krijgt het resultaat of de status PENDING
   * @return SCORED, MAP_NOT_READY (kaart van de buurt nog niet ingeladen) of UNAVAILABLE
   */
  public ScoreAttempt attempt(Walk walk) {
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
      compactor.compact(walk);
      return ScoreAttempt.SCORED;
    } catch (RestClientException ex) {
      boolean mapNotReady = isMapNotReady(ex);
      log.warn(
          "Punten van wandeling {} later opnieuw ({}): {}",
          walk.getWalkId(),
          mapNotReady ? "kaart nog niet ingeladen" : "score-service",
          ex.getMessage());
      walk.setStatus(WalkStatus.PENDING);
      walk.setDistanceMeters(distanceCalculator.distanceMeters(walk.getPoints()));
      return mapNotReady ? ScoreAttempt.MAP_NOT_READY : ScoreAttempt.UNAVAILABLE;
    }
  }

  private boolean isMapNotReady(RestClientException ex) {
    return ex instanceof HttpStatusCodeException status
        && status.getResponseBodyAsString().contains(MAP_NOT_READY);
  }
}
