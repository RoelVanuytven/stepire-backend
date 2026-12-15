package be.stepire.scoreservice.service;

import be.stepire.scoreservice.config.BirthdayRules;
import be.stepire.scoreservice.config.DailyRules;
import be.stepire.scoreservice.config.GoldenStreets;
import be.stepire.scoreservice.dto.MapStreet;
import be.stepire.scoreservice.dto.StreetPoints;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Bonussen bovenop de punten van één straat: de gouden straat (x3) of de jarige straat (x3, x5 bij
 * een rond jubileum), en de schatkist (+50). Goud en jarig tellen niet samen: de grootste wint.
 * Houdt ook de tellers voor de badges bij.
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
   * @param street de straat (met haar jarige dagen)
   * @param points de punten zonder deze bonussen (meer dan 0)
   * @return de punten met de bonussen
   */
  public StreetPoints apply(String playerId, LocalDate day, MapStreet street, StreetPoints points) {
    String streetId = street.streetId();
    StreetPoints result = points;
    int golden =
        GoldenStreets.isGolden(streetId, day, dailyRules.goldenEvery())
            ? GoldenStreets.MULTIPLIER
            : 1;
    int birthday = BirthdayRules.multiplier(street.anniversaries(), day);
    if (birthday > 1 && birthday >= golden) {
      int extra = result.points() * (birthday - 1);
      result =
          new StreetPoints(
              result.points() + extra,
              result.countedMeters(),
              result.breakdown().withBirthday(extra));
    } else if (golden > 1) {
      int extra = result.points() * (golden - 1);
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
