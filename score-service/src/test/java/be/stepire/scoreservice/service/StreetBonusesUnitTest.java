package be.stepire.scoreservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.scoreservice.config.DailyRules;
import be.stepire.scoreservice.dto.PointsBreakdown;
import be.stepire.scoreservice.dto.StreetPoints;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests: gouden straat (x3) en schatkist (+50) bovenop de punten van een straat. */
@ExtendWith(MockitoExtension.class)
class StreetBonusesUnitTest {

  private static final LocalDate DAY = LocalDate.of(2026, 12, 15);

  @Mock private TreasureService treasureService;
  @Mock private StatsRecorder statsRecorder;

  private StreetBonuses bonuses(int goldenEvery) {
    DailyRules defaults = DailyRules.defaults();
    DailyRules rules =
        new DailyRules(
            defaults.activeDayMeters(),
            defaults.decayPercent(),
            defaults.shieldAfterDays(),
            defaults.treasurePoints(),
            defaults.treasureRadiusMeters(),
            defaults.nightlyCron(),
            goldenEvery);
    return new StreetBonuses(treasureService, statsRecorder, rules);
  }

  @Test
  void testGoldenStreetTimesThreeThenTheTreasure() {
    when(treasureService.claim("a", DAY, "s1")).thenReturn(50);
    StreetPoints points = new StreetPoints(20, 202, new PointsBreakdown(20, 0, 0, 0));

    // Met "1 op 1" is elke straat goud.
    StreetPoints result = bonuses(1).apply("a", DAY, "s1", points);

    assertEquals(110, result.points());
    assertEquals(40, result.breakdown().goldenPoints());
    assertEquals(50, result.breakdown().treasurePoints());
    assertEquals(110, result.breakdown().total());
    verify(statsRecorder, times(2)).update(eq("a"), any());
  }

  @Test
  void testNoBonusWithoutGoldOrTreasure() {
    StreetPoints points = new StreetPoints(20, 202, new PointsBreakdown(20, 0, 0, 0));

    assertEquals(points, bonuses(0).apply("a", DAY, "s1", points));
  }
}
