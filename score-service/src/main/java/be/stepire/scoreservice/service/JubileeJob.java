package be.stepire.scoreservice.service;

import be.stepire.scoreservice.config.ScoreRules;
import be.stepire.scoreservice.dto.MapJubilee;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Elke nacht: welke straten zijn morgen 100, 150, 200 … jaar jarig (x5)? Wie in die gemeente punten
 * heeft, krijgt vandaag al een melding. Gewone verjaardagen (x3) blijven een verrassing.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JubileeJob {

  private final MapClient mapClient;
  private final StoryEventService storyEvents;
  private final ScoreRules rules;
  private final Clock clock;

  /** Meldt de jubilea van morgen. */
  @Scheduled(
      cron = "${stepire.score.daily.jubilee-cron:0 10 3 * * *}",
      zone = "${stepire.score.rules.time-zone}")
  public void run() {
    LocalDate today = LocalDate.now(clock.withZone(rules.zone()));
    Instant since = today.atStartOfDay(rules.zone()).toInstant();
    int sent = 0;
    for (MapJubilee jubilee : mapClient.jubilees(today.plusDays(1))) {
      try {
        sent += storyEvents.announce(jubilee, since);
      } catch (RuntimeException ex) {
        log.warn("Jubileum {} niet gemeld: {}", jubilee.streetId(), ex.getMessage());
      }
    }
    log.info("Jubilea voor {}: {} meldingen", today.plusDays(1), sent);
  }
}
