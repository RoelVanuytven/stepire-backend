package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.mapservice.dto.PlannedLoop;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests: lengtes en keuze van de lusplanner op punten. */
class LoopSelectorUnitTest {

  private final LoopSelector selector = new LoopSelector();

  private static PlannedLoop loop(String street, int meters, int points) {
    return new PlannedLoop(meters, points, 0, 0, List.of(street), List.of());
  }

  @Test
  void testLengthsGoFromBestToWorstCase() {
    List<Double> lengths = selector.lengthsFor(500);

    // 500 punten: op zijn best 2 km (x2,5), op zijn slechtst 6,5 km (1 per 10 m + 30%).
    assertEquals(5, lengths.size());
    assertEquals(2000, lengths.getFirst());
    assertEquals(6500, lengths.getLast());
    assertTrue(lengths.get(1) > lengths.getFirst());
  }

  @Test
  void testLengthsStayBetweenHalfAKilometreAndFifteen() {
    assertEquals(List.of(500.0), selector.lengthsFor(10).subList(0, 1));
    assertTrue(selector.lengthsFor(10).getLast() <= LoopSelector.MAX_METERS);
    assertEquals(
        List.of(12_000.0, 12_750.0, 13_500.0, 14_250.0, 15_000.0), selector.lengthsFor(3000));
  }

  @Test
  void testShortestLoopsThatReachTheGoalComeFirst() {
    List<PlannedLoop> chosen =
        selector.forPoints(
            List.of(
                loop("A", 5000, 900),
                loop("B", 3000, 520),
                loop("C", 2000, 300),
                loop("D", 4000, 700),
                loop("B", 3000, 520),
                loop("E", 6000, 1100)),
            500);

    assertEquals(
        List.of(3000, 4000, 5000), chosen.stream().map(PlannedLoop::lengthMeters).toList());
  }

  @Test
  void testWithoutAnyLoopReachingTheGoalTheMostPointsComeFirst() {
    List<PlannedLoop> chosen =
        selector.forPoints(
            List.of(loop("A", 2000, 120), loop("B", 4000, 300), loop("C", 3000, 250)), 1000);

    assertEquals(List.of(300, 250, 120), chosen.stream().map(PlannedLoop::expectedPoints).toList());
  }
}
