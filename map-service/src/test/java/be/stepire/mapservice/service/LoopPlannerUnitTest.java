package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.mapservice.dto.GeoPoint;
import be.stepire.mapservice.dto.PlannedLoop;
import be.stepire.mapservice.dto.StreetLines;
import be.stepire.mapservice.dto.StreetValue;
import be.stepire.mapservice.dto.TurnType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Unit tests: de lusplanner op een verzonnen dambord van straten (100 m tussen kruispunten). */
class LoopPlannerUnitTest {

  private static final double LAT = 51.21;
  private static final double LON = 5.22;
  private static final double STEP_LAT = 100 / 111_320.0;
  private static final double STEP_LON = 100 / (111_320.0 * Math.cos(Math.toRadians(LAT)));
  private static final int SIZE = 13;

  private final LoopPlanner planner = new LoopPlanner();

  /** Een dambord: rijen west-oost en kolommen zuid-noord, elk een straat van 1,2 km. */
  private static List<StreetLines> grid() {
    List<StreetLines> streets = new ArrayList<>();
    for (int i = 0; i < SIZE; i++) {
      List<GeoPoint> row = new ArrayList<>();
      List<GeoPoint> column = new ArrayList<>();
      for (int j = 0; j < SIZE; j++) {
        row.add(point(j, i));
        column.add(point(i, j));
      }
      streets.add(new StreetLines("rij-" + i, "Rij " + i, 1200, List.of(row)));
      streets.add(new StreetLines("kolom-" + i, "Kolom " + i, 1200, List.of(column)));
    }
    return streets;
  }

  private static GeoPoint point(int x, int y) {
    return new GeoPoint(LON + (x - SIZE / 2) * STEP_LON, LAT + (y - SIZE / 2) * STEP_LAT);
  }

  private static Map<String, StreetValue> values(boolean rowsAreNew) {
    Map<String, StreetValue> values = new HashMap<>();
    for (StreetLines street : grid()) {
      boolean isRow = street.streetId().startsWith("rij");
      values.put(
          street.streetId(), new StreetValue(street.name(), 1200, isRow == rowsAreNew, false));
    }
    return values;
  }

  @Test
  void testGivesAtMostThreeClosedLoopsNearTheWantedLength() {
    List<PlannedLoop> loops =
        planner.plan(StreetGraph.of(grid()), new GeoPoint(LON, LAT), 2000, values(true));

    assertFalse(loops.isEmpty());
    assertTrue(loops.size() <= 3);
    for (PlannedLoop loop : loops) {
      assertEquals(loop.line().getFirst(), loop.line().getLast());
      assertTrue(loop.lengthMeters() >= 1000 && loop.lengthMeters() <= 3400, "lengte");
      assertTrue(loop.expectedPoints() > 0);
      assertEquals(TurnType.START, loop.instructions().getFirst().turn());
      assertEquals(TurnType.FINISH, loop.instructions().getLast().turn());
      assertEquals(loop.lengthMeters(), loop.instructions().getLast().atMeters(), 1);
      assertTrue(loop.instructions().size() >= 4, "minstens drie afslagen in een driehoek");
    }
    assertTrue(loops.getFirst().expectedPoints() >= loops.getLast().expectedPoints());
  }

  @Test
  void testNewStreetsCountDouble() {
    StreetValue known = new StreetValue("Kerkstraat", 200, false, true);
    StreetValue fresh = new StreetValue("Kerkstraat", 200, true, false);

    // 202 m in een straat van 200 m: 20 punten, volledig x1,25 = 25; nieuw x2 = 50.
    assertEquals(25, LoopPlanner.expectedPoints(202, known));
    assertEquals(50, LoopPlanner.expectedPoints(202, fresh));
    // Hoogstens 2 x de lengte telt.
    assertEquals(50, LoopPlanner.expectedPoints(900, known));
  }

  @Test
  void testNoStreetsNoLoops() {
    assertTrue(
        planner.plan(StreetGraph.of(List.of()), new GeoPoint(LON, LAT), 2000, Map.of()).isEmpty());
  }

  @Test
  void testShortestPathAvoidsUsedStreetsWhenItCan() {
    StreetGraph graph = StreetGraph.of(grid());
    int from = graph.nearest(point(2, 2));
    int to = graph.nearest(point(4, 2));
    Map<Long, Integer> used = new HashMap<>();

    StreetGraph.Path first = graph.shortest(from, to, used, 4);
    first.edges().forEach(edge -> used.merge(edge.key(), 1, Integer::sum));
    StreetGraph.Path back = graph.shortest(to, from, used, 4);

    assertEquals(2, first.edges().size());
    assertTrue(back.edges().size() > 2, "terug langs een andere weg");
  }
}
