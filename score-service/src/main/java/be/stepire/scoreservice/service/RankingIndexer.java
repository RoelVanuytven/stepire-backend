package be.stepire.scoreservice.service;

import be.stepire.scoreservice.config.RankingProperties;
import be.stepire.scoreservice.dto.RankingArea;
import be.stepire.scoreservice.dto.RankingType;
import be.stepire.scoreservice.dto.RankingsChangedEvent;
import be.stepire.scoreservice.repository.RankingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Houdt de rankings in Redis bij. Na elke wandeling (en na een verwijderd account) bouwt hij de
 * rankings van de geraakte gebieden opnieuw op uit MySQL.
 *
 * <p>Dat gebeurt pas <em>na</em> het bewaren van de transactie: zo staat er nooit een ranking in
 * Redis van punten die uiteindelijk niet bewaard werden. Lukt Redis niet, dan gaat de wandeling
 * gewoon door; de ranking wordt dan opnieuw opgebouwd bij de volgende vraag of na het verlopen van
 * de sleutel.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RankingIndexer {

  private final RankingCalculator calculator;
  private final RankingRepository rankingRepository;
  private final RankingProperties properties;

  /**
   * Bouwt de rankings van de gewijzigde gebieden opnieuw op.
   *
   * @param event de gewijzigde gebieden
   */
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
  public void onRankingsChanged(RankingsChangedEvent event) {
    for (RankingArea area : event.areas()) {
      try {
        refresh(area);
      } catch (RuntimeException ex) {
        log.warn("Ranking {} bijwerken mislukt: {}", area.key(RankingType.EMPIRE), ex.getMessage());
      }
    }
  }

  /**
   * Bouwt de twee rankings (rijk en punten) van één gebied opnieuw op.
   *
   * @param area het gebied
   */
  public void refresh(RankingArea area) {
    rankingRepository.replace(
        area.key(RankingType.EMPIRE), calculator.empire(area), properties.timeToLive());
    rankingRepository.replace(
        area.key(RankingType.POINTS), calculator.points(area), properties.timeToLive());
  }
}
