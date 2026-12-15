package be.stepire.walkservice.service;

import be.stepire.walkservice.model.Walk;
import be.stepire.walkservice.model.WalkStatus;
import be.stepire.walkservice.repository.WalkRepository;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Kort gescoorde wandelingen in die hun ruwe GPS-punten nog hebben (sinds 0.17.0).
 *
 * <p>Nieuwe wandelingen worden meteen na het scoren ingekort; deze taak doet de oudere (van vóór
 * 0.17.0) en alles wat ooit tussen de mazen viel. Ze draait 2 minuten na het starten en daarna elke
 * 6 uur, telkens in porties van 100.
 */
@Slf4j
@Component
public class WalkCompactionJob {

  /** Veiligheidsgrens: hoogstens zoveel porties per beurt. */
  private static final int MAX_BATCHES = 200;

  private final WalkRepository walkRepository;
  private final WalkCompactor compactor;
  private final boolean enabled;

  /**
   * Maakt de taak.
   *
   * @param walkRepository wandelingen
   * @param compactor kort één wandeling in
   * @param enabled aan of uit ({@code stepire.walk.compact.job-enabled}, uit in de tests)
   */
  public WalkCompactionJob(
      WalkRepository walkRepository,
      WalkCompactor compactor,
      @Value("${stepire.walk.compact.job-enabled:true}") boolean enabled) {
    this.walkRepository = walkRepository;
    this.compactor = compactor;
    this.enabled = enabled;
  }

  /**
   * Taak: alle gescoorde wandelingen met ruwe punten inkorten.
   *
   * @return het aantal ingekorte wandelingen
   */
  @Scheduled(
      initialDelayString = "${stepire.walk.compact.initial-delay:PT2M}",
      fixedDelayString = "${stepire.walk.compact.delay:PT6H}")
  public int compactOldWalks() {
    if (!enabled) {
      return 0;
    }
    int total = 0;
    for (int batch = 0; batch < MAX_BATCHES; batch++) {
      List<Walk> walks = walkRepository.findFirst100ByStatusAndPointsIsNotNull(WalkStatus.SCORED);
      List<Walk> compacted = walks.stream().filter(compactor::compact).toList();
      if (compacted.isEmpty()) {
        break;
      }
      walkRepository.saveAll(compacted);
      total += compacted.size();
    }
    if (total > 0) {
      log.info("{} wandelingen ingekort (ruwe GPS-punten weg, spoor vereenvoudigd)", total);
    }
    return total;
  }
}
