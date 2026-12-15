package be.stepire.scoreservice.service;

import be.stepire.scoreservice.config.ScoreRules;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Elke nacht: de 1%-regel en het schild voor gisteren, voor elke speler met punten. Elke speler in
 * een eigen transactie: een fout bij één speler houdt de anderen niet tegen.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DailyRulesJob {

  private final StreetScoreRepository scoreRepository;
  private final DailyRulesService dailyRulesService;
  private final ScoreRules rules;
  private final Clock clock;

  /** Verwerkt gisteren (tijdzone van de regels). */
  @Scheduled(
      cron = "${stepire.score.daily.nightly-cron}",
      zone = "${stepire.score.rules.time-zone}")
  public void run() {
    LocalDate yesterday = LocalDate.now(clock.withZone(rules.zone())).minusDays(1);
    int done = 0;
    for (String playerId : scoreRepository.findPlayerIdsWithPoints()) {
      try {
        dailyRulesService.processPlayer(playerId, yesterday);
        done++;
      } catch (RuntimeException ex) {
        log.warn("Dagregels voor {} mislukt: {}", playerId, ex.getMessage());
      }
    }
    log.info("Dagregels voor {}: {} spelers verwerkt", yesterday, done);
  }
}
