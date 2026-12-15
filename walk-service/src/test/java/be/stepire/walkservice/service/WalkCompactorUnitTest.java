package be.stepire.walkservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.walkservice.TestWalks;
import be.stepire.walkservice.model.GpsPointValue;
import be.stepire.walkservice.model.Walk;
import be.stepire.walkservice.model.WalkStatus;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests van het zuinig bewaren van een gescoorde wandeling. */
class WalkCompactorUnitTest {

  private final WalkCompactor compactor = TestWalks.compactor();

  @Test
  void testScoredWalkLosesRawPointsAndKeepsShortTrack() {
    Walk walk = walk(WalkStatus.SCORED, straightLine(50));

    assertTrue(compactor.compact(walk));

    assertNull(walk.getPoints());
    assertEquals(50, walk.getRawPointCount());
    assertEquals(2, walk.getTrack().getCoordinates().size());
    assertNotNull(walk.getCompactedAt());
  }

  @Test
  void testPendingWalkKeepsItsPointsForScoringLater() {
    Walk walk = walk(WalkStatus.PENDING, straightLine(50));

    assertFalse(compactor.compact(walk));
    assertEquals(50, walk.getPoints().size());
  }

  @Test
  void testInaccurateSpikeDoesNotStayInTheTrack() {
    List<GpsPointValue> points = straightLine(50);
    GpsPointValue middle = points.get(25);
    points.set(25, new GpsPointValue(middle.lat(), middle.lon() + 0.002, middle.time(), 80));

    Walk walk = walk(WalkStatus.SCORED, points);
    compactor.compact(walk);
    assertEquals(2, walk.getTrack().getCoordinates().size());
  }

  @Test
  void testAlreadyCompactedWalkIsLeftAlone() {
    Walk walk = walk(WalkStatus.SCORED, null);

    assertFalse(compactor.compact(walk));
  }

  private Walk walk(WalkStatus status, List<GpsPointValue> points) {
    return Walk.builder().walkId("w1").status(status).points(points).build();
  }

  private List<GpsPointValue> straightLine(int count) {
    List<GpsPointValue> points = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      points.add(new GpsPointValue(51.17, 5.17 + i * 0.00007, TestWalks.START.plusSeconds(i), 6));
    }
    return points;
  }
}
