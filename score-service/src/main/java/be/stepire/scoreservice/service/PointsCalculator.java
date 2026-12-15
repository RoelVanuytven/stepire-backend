package be.stepire.scoreservice.service;

import be.stepire.scoreservice.config.ScoreRules;
import be.stepire.scoreservice.dto.PointsBreakdown;
import be.stepire.scoreservice.dto.StreetPoints;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * De puntenregels voor één straat in één wandeling.
 *
 * <ul>
 *   <li>1 punt per 10 meter gewandeld in de straat.
 *   <li>Per dag telt hoogstens 2 x de lengte van de straat (2 doortochten).
 *   <li>Minstens 90% van de straat bewandeld: 25% extra.
 *   <li>De eerste keer ooit in deze straat: dubbel.
 *   <li>Regen of vrieskou tijdens de wandeling (weerbonus): x1,5.
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class PointsCalculator {

  private final ScoreRules rules;

  /**
   * Berekent de punten.
   *
   * @param walkedMeters meters gewandeld in de straat tijdens deze wandeling
   * @param lengthMeters lengte van de straat
   * @param coverage deel van de straat dat bewandeld is (0 tot 1)
   * @param firstTime true als de speler hier nog nooit punten haalde
   * @param metersToday meters die vandaag al punten opleverden in deze straat
   * @param weatherMultiplier vermenigvuldiging van de weerbonus (1 zonder bonus)
   * @return de punten en de meters die meetelden
   */
  public StreetPoints calculate(
      double walkedMeters,
      int lengthMeters,
      double coverage,
      boolean firstTime,
      int metersToday,
      double weatherMultiplier) {
    double budget = Math.max(0, (double) rules.dailyPasses() * lengthMeters - metersToday);
    double counted = Math.min(walkedMeters, budget);
    int base = (int) Math.floor(counted / rules.metersPerPoint());
    if (base == 0) {
      return StreetPoints.NONE;
    }
    double full = coverage >= rules.fullStreetRatio() ? base * rules.fullStreetBonus() : base;
    double discovered = firstTime ? full * rules.firstTimeMultiplier() : full;
    int total = (int) Math.floor(discovered * weatherMultiplier);
    int afterFull = (int) Math.floor(full);
    int afterDiscovery = (int) Math.floor(discovered);
    PointsBreakdown breakdown =
        new PointsBreakdown(
            base, afterFull - base, afterDiscovery - afterFull, total - afterDiscovery);
    return new StreetPoints(total, (int) Math.round(counted), breakdown);
  }
}
