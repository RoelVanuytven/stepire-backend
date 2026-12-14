package be.stepire.scoreservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.scoreservice.TestStreets;
import be.stepire.scoreservice.config.ScoreRules;
import be.stepire.scoreservice.dto.CleanTrack;
import be.stepire.scoreservice.dto.GpsPoint;
import be.stepire.scoreservice.dto.LocalProjection;
import be.stepire.scoreservice.dto.ProjectedStreet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Unit tests van het koppelen van het spoor aan straten en van "volledig bewandeld". */
class StreetMatcherUnitTest {

  private final ScoreRules rules = ScoreRules.defaults();
  private final TrackCleaner cleaner = new TrackCleaner(rules);
  private final StreetMatcher matcher = new StreetMatcher(rules);
  private final CoverageCalculator coverage = new CoverageCalculator(rules);
  private final LocalProjection projection =
      new LocalProjection(TestStreets.KERK_LAT, TestStreets.WEST);
  private final List<ProjectedStreet> streets =
      TestStreets.all().stream().map(s -> new StreetProjector().project(s, projection)).toList();

  @Test
  void testWalkingTheKerkstraatGivesItsWholeLength() {
    Map<String, Double> walked = walked(TestStreets.kerkstraat(TestStreets.MONDAY));

    assertEquals(202, walked.get("dorp-kerkstraat"), 3);
    // De Dorpsstraat kruist ze wel, maar het spoor ligt op de Kerkstraat.
    assertFalse(walked.containsKey("dorp-dorpsstraat"));
    assertFalse(walked.containsKey("dorp-molenweg"));
  }

  @Test
  void testWalkingTenMetersNextToTheStreetCountsExceptWhereTheCrossingStreetIsCloser() {
    double tenMetersNorth = TestStreets.KERK_LAT + 10 / 111_195.0;
    Map<String, Double> walked =
        walked(
            TestStreets.walk(
                tenMetersNorth,
                TestStreets.WEST,
                tenMetersNorth,
                TestStreets.EAST,
                TestStreets.MONDAY));

    // Binnen 10 m van de Dorpsstraat ligt die dichterbij: daar gaan ongeveer 20 m naartoe.
    assertEquals(182, walked.get("dorp-kerkstraat"), 3);
    assertEquals(20, walked.get("dorp-dorpsstraat"), 3);
  }

  @Test
  void testWalkingFiftyMetersAwayOnlyCountsWhereItCrossesAStreet() {
    double fiftyMetersNorth = TestStreets.KERK_LAT + 50 / 111_195.0;
    Map<String, Double> walked =
        walked(
            TestStreets.walk(
                fiftyMetersNorth,
                TestStreets.WEST,
                fiftyMetersNorth,
                TestStreets.EAST,
                TestStreets.MONDAY));

    assertFalse(walked.containsKey("dorp-kerkstraat"));
    assertFalse(walked.containsKey("dorp-molenweg"));
    // Het spoor kruist de Dorpsstraat: 20 m speling aan elke kant.
    assertEquals(40, walked.get("dorp-dorpsstraat"), 3);
  }

  @Test
  void testWalkingTheDorpsstraatSplitsBetweenStreetsOnlyAtTheCrossing() {
    Map<String, Double> walked =
        walked(TestStreets.walk(51.1690, 5.1715, 51.1710, 5.1715, TestStreets.MONDAY));

    assertEquals(222, walked.get("dorp-dorpsstraat"), 3);
    assertTrue(walked.getOrDefault("dorp-kerkstraat", 0.0) < 3);
  }

  @Test
  void testCoverageOfWholeAndHalfStreet() {
    double whole = coverageOfKerkstraat(TestStreets.kerkstraat(TestStreets.MONDAY));
    double half =
        coverageOfKerkstraat(
            TestStreets.walk(
                TestStreets.KERK_LAT,
                TestStreets.WEST,
                TestStreets.KERK_LAT,
                5.17145,
                TestStreets.MONDAY));

    assertEquals(1.0, whole, 0.001);
    // De eerste helft plus 20 m speling: ongeveer 60%.
    assertEquals(0.6, half, 0.06);
  }

  private Map<String, Double> walked(List<GpsPoint> points) {
    CleanTrack track = cleaner.clean(points);
    return matcher.walkedMeters(track.segments(), streets, projection);
  }

  private double coverageOfKerkstraat(List<GpsPoint> points) {
    List<double[]> track =
        cleaner.clean(points).segments().stream()
            .map(s ->
                new double[] {
                  projection.x(s.from().lon()),
                  projection.y(s.from().lat()),
                  projection.x(s.to().lon()),
                  projection.y(s.to().lat())
                })
            .toList();
    return coverage.coverage(streets.getFirst(), track);
  }
}
