package be.stepire.scoreservice.service;

import be.stepire.scoreservice.config.DailyRules;
import be.stepire.scoreservice.config.GoldenStreets;
import be.stepire.scoreservice.dto.StreetPoints;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Bonussen bovenop de punten van één straat: de gouden straat (x3) en de schatkist (+50). Houdt ook
 * de tellers voor de badges bij.
 */
@Service
@RequiredArgsConstructor
public class StreetBonuses {

  private final TreasureService treasureService;
  private final StatsRecorder statsRecorder;
  private final DailyRules dailyRules;

  /**
   * Voegt de bonussen toe.
   *
   * @param playerId de speler
   * @param day de dag van de wandeling
   * @param streetId de straat
   * @param points de punten zonder deze bonussen (meer dan 0)
   * @return de punten met de bonussen
   */
  public StreetPoints apply(String playerId, LocalDate day, String streetId, StreetPoints points) {
    StreetPoints result = points;
    if (GoldenStreets.isGolden(streetId, day, dailyRules.goldenEvery())) {
      int extra = result.points() * (GoldenStreets.MULTIPLIER - 1);
      result =
          new StreetPoints(
              result.points() + extra,
              result.countedMeters(),
              result.breakdown().withGolden(extra));
      statsRecorder.update(playerId, stats -> stats.setGoldenStreets(stats.getGoldenStreets() + 1));
    }
    int treasure = treasureService.claim(playerId, day, streetId);
    if (treasure > 0) {
      result =
          new StreetPoints(
              result.points() + treasure,
              result.countedMeters(),
              result.breakdown().withTreasure(treasure));
      statsRecorder.update(playerId, stats -> stats.setTreasures(stats.getTreasures() + 1));
    }
    return result;
  }
}
