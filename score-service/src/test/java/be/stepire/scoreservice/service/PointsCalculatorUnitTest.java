package be.stepire.scoreservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import be.stepire.scoreservice.config.ScoreRules;
import be.stepire.scoreservice.dto.PointsBreakdown;
import be.stepire.scoreservice.dto.StreetPoints;
import org.junit.jupiter.api.Test;

/** Unit tests van de puntenregels. */
class PointsCalculatorUnitTest {

  private final PointsCalculator calculator = new PointsCalculator(ScoreRules.defaults());

  @Test
  void testOnePointPerTenMeters() {
    StreetPoints points = calculator.calculate(95, 500, 0.2, false, 0, 1.0);

    assertEquals(9, points.points());
    assertEquals(95, points.countedMeters());
  }

  @Test
  void testFullStreetGivesTwentyFivePercentExtra() {
    assertEquals(25, calculator.calculate(200, 202, 0.9, false, 0, 1.0).points());
    assertEquals(20, calculator.calculate(200, 202, 0.89, false, 0, 1.0).points());
  }

  @Test
  void testFirstTimeIsDouble() {
    assertEquals(40, calculator.calculate(200, 500, 0.4, true, 0, 1.0).points());
  }

  @Test
  void testAllBonusesTogether() {
    // 20 x 1,25 x 2 = 50
    assertEquals(50, calculator.calculate(202, 202, 1.0, true, 0, 1.0).points());
  }

  @Test
  void testAtMostTwoPassesPerDay() {
    // Straat van 100 m: vandaag hoogstens 200 m; al 150 m geteld, dus nog 50 m.
    StreetPoints points = calculator.calculate(300, 100, 0.5, false, 150, 1.0);

    assertEquals(5, points.points());
    assertEquals(50, points.countedMeters());
  }

  @Test
  void testBudgetUsedUpGivesNothing() {
    StreetPoints points = calculator.calculate(300, 100, 1.0, false, 200, 1.0);

    assertEquals(0, points.points());
    assertEquals(0, points.countedMeters());
  }

  @Test
  void testLessThanTenMetersGivesNothing() {
    assertEquals(0, calculator.calculate(9.9, 100, 1.0, true, 0, 1.0).points());
  }

  @Test
  void testWeatherBonusMultipliesTheEndResult() {
    // 202 m = 20 punten; volledig x 1,25; eerste keer x 2; regen x 1,5 = 75 punten.
    assertEquals(75, calculator.calculate(202, 202, 1.0, true, 0, 1.5).points());
  }

  @Test
  void testBreakdownAddsUpToTheTotal() {
    // 202 m = 20 basis; volledig +5 = 25; eerste keer +25 = 50; regen +25 = 75.
    StreetPoints points = calculator.calculate(202, 202, 1.0, true, 0, 1.5);

    assertEquals(new PointsBreakdown(20, 5, 25, 25), points.breakdown());
    assertEquals(points.points(), points.breakdown().total());
  }

  @Test
  void testBreakdownWithoutBonuses() {
    StreetPoints points = calculator.calculate(95, 500, 0.2, false, 0, 1.0);

    assertEquals(new PointsBreakdown(9, 0, 0, 0), points.breakdown());
  }

  @Test
  void testBreakdownRoundsDownLikeTheTotal() {
    // 13 basis x 1,25 = 16,25 -> 16 (+3); x 1,5 = 24,375 -> 24 (+8).
    StreetPoints points = calculator.calculate(130, 130, 0.95, false, 0, 1.5);

    assertEquals(new PointsBreakdown(13, 3, 0, 8), points.breakdown());
    assertEquals(24, points.points());
  }

  @Test
  void testGroupBonusComesAfterTheWeather() {
    // 50 punten (volledig, eerste keer) x 1,5 regen = 75; x 1,35 groep = 101,25 -> 101 (+26).
    StreetPoints points = calculator.calculate(202, 202, 1.0, true, 0, 1.5, 1.35);

    assertEquals(new PointsBreakdown(20, 5, 25, 25, 0, 26), points.breakdown());
    assertEquals(101, points.points());
  }

  @Test
  void testWeatherMultiplierFromTheRules() {
    ScoreRules rules = ScoreRules.defaults();

    assertEquals(1.5, rules.multiplierFor("RAIN"));
    assertEquals(1.5, rules.multiplierFor("FROST"));
    assertEquals(1.0, rules.multiplierFor("NONE"));
    assertEquals(1.0, rules.multiplierFor(null));
  }
}
