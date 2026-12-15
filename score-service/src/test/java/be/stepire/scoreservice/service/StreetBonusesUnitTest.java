package be.stepire.scoreservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.scoreservice.config.BirthdayRules;
import be.stepire.scoreservice.config.DailyRules;
import be.stepire.scoreservice.dto.Anniversary;
import be.stepire.scoreservice.dto.MapStreet;
import be.stepire.scoreservice.dto.PointsBreakdown;
import be.stepire.scoreservice.dto.StreetPoints;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests: gouden of jarige straat (x3/x5) en schatkist (+50) bovenop de punten. */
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
    StreetPoints result = bonuses(1).apply("a", DAY, street(null), points);

    assertEquals(110, result.points());
    assertEquals(40, result.breakdown().goldenPoints());
    assertEquals(50, result.breakdown().treasurePoints());
    assertEquals(110, result.breakdown().total());
    verify(statsRecorder, times(2)).update(eq("a"), any());
  }

  @Test
  void testNoBonusWithoutGoldOrTreasure() {
    StreetPoints points = new StreetPoints(20, 202, new PointsBreakdown(20, 0, 0, 0));

    assertEquals(points, bonuses(0).apply("a", DAY, street(null), points));
  }

  @Test
  void testBirthdayTimesThreeAndJubileeTimesFiveWithoutGold() {
    StreetPoints points = new StreetPoints(20, 202, new PointsBreakdown(20, 0, 0, 0));

    StreetPoints birthday =
        bonuses(0)
            .apply("a", DAY, street(List.of(new Anniversary("GEBOORTE", 12, 15, 1900))), points);
    StreetPoints jubilee =
        bonuses(0)
            .apply("a", DAY, street(List.of(new Anniversary("GEBOORTE", 12, 15, 1826))), points);

    assertEquals(60, birthday.points());
    assertEquals(40, birthday.breakdown().birthdayPoints());
    assertEquals(100, jubilee.points());
    assertEquals(80, jubilee.breakdown().birthdayPoints());
    assertEquals(0, jubilee.breakdown().goldenPoints());
  }

  @Test
  void testGoldAndBirthdayDoNotAddUpTheBiggestWins() {
    StreetPoints points = new StreetPoints(20, 202, new PointsBreakdown(20, 0, 0, 0));

    StreetPoints both =
        bonuses(1)
            .apply("a", DAY, street(List.of(new Anniversary("FEESTDAG", 12, 15, null))), points);
    StreetPoints jubilee =
        bonuses(1)
            .apply("a", DAY, street(List.of(new Anniversary("STERFDAG", 12, 15, 1726))), points);

    assertEquals(60, both.points());
    assertEquals(40, both.breakdown().birthdayPoints());
    assertEquals(0, both.breakdown().goldenPoints());
    assertEquals(100, jubilee.points());
  }

  @Test
  void testOtherDayOrFutureYearIsNoBirthday() {
    assertEquals(
        1, BirthdayRules.multiplier(List.of(new Anniversary("GEBOORTE", 12, 16, 1900)), DAY));
    assertEquals(
        1, BirthdayRules.multiplier(List.of(new Anniversary("GEBOORTE", 12, 15, 2026)), DAY));
    assertEquals(1, BirthdayRules.multiplier(null, DAY));
    assertEquals(
        3,
        BirthdayRules.multiplier(
            List.of(new Anniversary("GEBOORTE", 2, 29, 1904)), LocalDate.of(2027, 2, 28)));
  }

  private static MapStreet street(List<Anniversary> anniversaries) {
    return new MapStreet("s1", "Straat", "d", "m", 200, List.of(), null, anniversaries);
  }
}
