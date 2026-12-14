package be.stepire.scoreservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.scoreservice.TestStreets;
import be.stepire.scoreservice.config.ScoreRules;
import be.stepire.scoreservice.dto.CleanTrack;
import be.stepire.scoreservice.dto.GpsPoint;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests van de bescherming tegen valsspelen. */
class TrackCleanerUnitTest {

  private final TrackCleaner cleaner = new TrackCleaner(ScoreRules.defaults());
  private final Instant t0 = TestStreets.MONDAY;

  @Test
  void testWalkingPaceCountsFully() {
    CleanTrack track = cleaner.clean(TestStreets.kerkstraat(t0));

    assertEquals(202, track.distanceMeters(), 2);
    assertEquals(29, track.segments().size());
  }

  @Test
  void testInaccuratePointsAreDropped() {
    List<GpsPoint> points = new ArrayList<>(TestStreets.kerkstraat(t0));
    GpsPoint middle = points.get(10);
    points.set(10, new GpsPoint(middle.lat(), middle.lon(), middle.time(), 40));

    CleanTrack track = cleaner.clean(points);

    // Het punt valt weg; de twee stukken errond worden één stuk van 14 m.
    assertEquals(28, track.segments().size());
    assertEquals(202, track.distanceMeters(), 2);
  }

  @Test
  void testPointsAreSortedOnTime() {
    List<GpsPoint> points = new ArrayList<>(TestStreets.kerkstraat(t0));
    java.util.Collections.reverse(points);

    assertEquals(202, cleaner.clean(points).distanceMeters(), 2);
  }

  @Test
  void testCyclingIsNotCounted() {
    // 202 m in 30 seconden: ongeveer 24 km/u.
    List<GpsPoint> points =
        List.of(point(TestStreets.WEST, 0), point(5.17145, 15), point(TestStreets.EAST, 30));

    CleanTrack track = cleaner.clean(points);

    assertTrue(track.segments().isEmpty());
    assertEquals(0, track.distanceMeters());
  }

  @Test
  void testJumpIsNotCountedButWalkingAfterwardsIs() {
    // Sprong van 202 m (in 5 minuten: traag genoeg, maar te ver), daarna 7 m wandelen.
    List<GpsPoint> points =
        List.of(point(TestStreets.WEST, 0), point(TestStreets.EAST, 300), point(5.1730, 305));

    CleanTrack track = cleaner.clean(points);

    assertEquals(1, track.segments().size());
    assertEquals(7, track.distanceMeters(), 1);
  }

  @Test
  void testTwoPlacesAtTheSameMomentIgnoresTheSecond() {
    List<GpsPoint> points =
        List.of(point(TestStreets.WEST, 0), point(5.1701, 0), point(5.1701, 10));

    CleanTrack track = cleaner.clean(points);

    assertEquals(1, track.segments().size());
  }

  @Test
  void testStandingStillGivesNoSegments() {
    List<GpsPoint> points = List.of(point(TestStreets.WEST, 0), point(TestStreets.WEST, 60));

    assertTrue(cleaner.clean(points).segments().isEmpty());
  }

  private GpsPoint point(double lon, long seconds) {
    return new GpsPoint(TestStreets.KERK_LAT, lon, t0.plusSeconds(seconds), 5);
  }
}
