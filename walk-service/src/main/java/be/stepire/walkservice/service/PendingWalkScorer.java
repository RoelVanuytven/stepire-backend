package be.stepire.walkservice.service;

import be.stepire.walkservice.config.WalkProperties;
import be.stepire.walkservice.model.Walk;
import be.stepire.walkservice.model.WalkStatus;
import be.stepire.walkservice.repository.WalkRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Geplande taak: laat elke minuut de wandelingen zonder punten (PENDING) opnieuw berekenen. Zo
 * krijgt een speler zijn punten alsnog als de score-service even plat lag.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PendingWalkScorer {

  private final WalkProperties properties;
  private final WalkRepository walkRepository;
  private final WalkScorer walkScorer;

  /** Probeert elke wandeling met status PENDING opnieuw; stopt bij de eerste mislukking. */
  @Scheduled(
      initialDelayString = "${stepire.walk.retry-delay:PT1M}",
      fixedDelayString = "${stepire.walk.retry-delay:PT1M}")
  public void scorePendingWalks() {
    if (!properties.retryEnabled()) {
      return;
    }
    for (Walk walk : walkRepository.findByStatus(WalkStatus.PENDING)) {
      ScoreAttempt attempt = walkScorer.attempt(walk);
      if (attempt == ScoreAttempt.UNAVAILABLE) {
        // De score-service is nog niet terug: de rest heeft ook geen zin.
        return;
      }
      if (attempt == ScoreAttempt.MAP_NOT_READY) {
        // Deze buurt komt nog in de kaart; de andere wandelingen kunnen wel verder.
        continue;
      }
      walkRepository.save(walk);
      log.info("Punten van wandeling {} alsnog berekend", walk.getWalkId());
    }
  }
}
