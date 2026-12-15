package be.stepire.walkservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.walkservice.model.GpsPointValue;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Unit tests van het inkorten van een GPS-spoor (Douglas-Peucker). */
class TrackSimplifierUnitTest {

  private static final Instant T = Instant.parse("2026-12-15T15:00:00Z");
  private static final double METER_LAT = 1 / 111_195.0;

  private final TrackSimplifier simplifier = new TrackSimplifier();

  @Test
  void testStraightStreetKeepsOnlyStartAndEnd() {
    List<GpsPointValue> straight = new ArrayList<>();
    for (int i = 0; i <= 60; i++) {
      straight.add(point(51.17 + i * 5 * METER_LAT, 5.17));
    }

    List<GpsPointValue> kept = simplifier.simplify(straight, 3);

    assertEquals(List.of(straight.getFirst(), straight.getLast()), kept);
  }

  @Test
  void testCornerIsKept() {
    List<GpsPointValue> corner = new ArrayList<>();
    for (int i = 0; i <= 20; i++) {
      corner.add(point(51.17 + i * 5 * METER_LAT, 5.17));
    }
    GpsPointValue turn = corner.getLast();
    for (int i = 1; i <= 20; i++) {
      corner.add(point(turn.lat(), 5.17 + i * 0.00007));
    }

    List<GpsPointValue> kept = simplifier.simplify(corner, 3);

    assertEquals(List.of(corner.getFirst(), turn, corner.getLast()), kept);
  }

  @Test
  void testGpsNoiseWithinToleranceDisappears() {
    Random random = new Random(42);
    List<GpsPointValue> noisy = new ArrayList<>();
    for (int i = 0; i <= 200; i++) {
      double noise = (random.nextDouble() - 0.5) * 2 * METER_LAT; // ±1 m
      noisy.add(point(51.17 + i * 5 * METER_LAT, 5.17 + noise));
    }

    List<GpsPointValue> kept = simplifier.simplify(noisy, 3);

    assertTrue(kept.size() <= 3, "kept " + kept.size());
  }

  @Test
  void testTwentyThousandPointsWithoutStackProblems() {
    List<GpsPointValue> zigzag = new ArrayList<>();
    for (int i = 0; i < 20_000; i++) {
      zigzag.add(point(51.17 + i * 5 * METER_LAT, 5.17 + (i % 2) * 0.001));
    }

    assertEquals(20_000, simplifier.simplify(zigzag, 3).size());
  }

  @Test
  void testTwoPointsStayTwoPoints() {
    List<GpsPointValue> two = List.of(point(51.17, 5.17), point(51.18, 5.17));

    assertEquals(two, simplifier.simplify(two, 3));
  }

  private GpsPointValue point(double lat, double lon) {
    return new GpsPointValue(lat, lon, T, 5);
  }
}
