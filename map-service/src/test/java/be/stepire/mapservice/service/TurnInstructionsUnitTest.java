package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.mapservice.dto.GeoPoint;
import be.stepire.mapservice.dto.LoopInstruction;
import be.stepire.mapservice.dto.StreetLines;
import be.stepire.mapservice.dto.StreetValue;
import be.stepire.mapservice.dto.TurnType;
import be.stepire.mapservice.service.StreetGraph.Edge;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Unit tests: afslagen voor de gesproken route, op kleine verzonnen stukjes stratennet. */
class TurnInstructionsUnitTest {

  private static final double LAT = 51.21;
  private static final double LON = 5.22;
  private static final double METER_LAT = 1 / 111_320.0;
  private static final double METER_LON = 1 / (111_320.0 * Math.cos(Math.toRadians(LAT)));

  /** Een punt op x meter oost en y meter noord van het vertrekpunt. */
  private static GeoPoint at(double x, double y) {
    return new GeoPoint(LON + x * METER_LON, LAT + y * METER_LAT);
  }

  /** Een straat als rechte lijnstukken, met een punt om de 10 m. */
  private static StreetLines street(String id, String name, GeoPoint... corners) {
    List<GeoPoint> points = new ArrayList<>();
    for (int c = 0; c + 1 < corners.length; c++) {
      GeoPoint a = corners[c];
      GeoPoint b = corners[c + 1];
      int steps = (int) Math.round(StreetGraph.distance(a, b) / 10);
      for (int s = 0; s < steps; s++) {
        double f = (double) s / steps;
        points.add(
            new GeoPoint(a.lon() + f * (b.lon() - a.lon()), a.lat() + f * (b.lat() - a.lat())));
      }
    }
    points.add(corners[corners.length - 1]);
    return new StreetLines(id, name, 200, List.of(points));
  }

  private static Map<String, StreetValue> values(List<StreetLines> streets) {
    Map<String, StreetValue> values = new HashMap<>();
    for (StreetLines street : streets) {
      values.put(street.streetId(), new StreetValue(street.name(), 200, false, false));
    }
    return values;
  }

  /** De instructies van de kortste weg van {@code from} naar {@code to}. */
  private static List<LoopInstruction> walk(List<StreetLines> streets, GeoPoint from, GeoPoint to) {
    StreetGraph graph = StreetGraph.of(streets);
    List<Edge> route = graph.shortest(graph.nearest(from), graph.nearest(to), Map.of(), 0).edges();
    return TurnInstructions.of(graph, route, values(streets));
  }

  private static List<TurnType> turns(List<LoopInstruction> instructions) {
    return instructions.stream().map(LoopInstruction::turn).toList();
  }

  @Test
  void testTurnsRightIntoANewStreet() {
    List<StreetLines> streets =
        List.of(
            street("a", "Astraat", at(0, 0), at(0, 200)),
            street("b", "Bstraat", at(0, 200), at(200, 200)));

    List<LoopInstruction> instructions = walk(streets, at(0, 0), at(200, 200));

    assertEquals(List.of(TurnType.START, TurnType.RIGHT, TurnType.FINISH), turns(instructions));
    assertEquals("Astraat", instructions.get(0).streetName());
    assertEquals("Bstraat", instructions.get(1).streetName());
    assertEquals(200, instructions.get(1).atMeters(), 2);
    assertEquals(400, instructions.get(2).atMeters(), 2);
    assertEquals("", instructions.get(2).streetName());
  }

  @Test
  void testTurnsLeftAndPointIsLonLat() {
    List<StreetLines> streets =
        List.of(
            street("a", "Astraat", at(0, 0), at(0, 200)),
            street("b", "Bstraat", at(0, 200), at(-200, 200)));

    List<LoopInstruction> instructions = walk(streets, at(0, 0), at(-200, 200));

    assertEquals(TurnType.LEFT, instructions.get(1).turn());
    assertEquals(LON, instructions.get(1).point().get(0), 1e-6);
    assertEquals(LAT + 200 * METER_LAT, instructions.get(1).point().get(1), 1e-6);
  }

  @Test
  void testSaysNothingWhenGoingStraightOverACrossingInTheSameStreet() {
    List<StreetLines> streets =
        List.of(
            street("a", "Astraat", at(0, 0), at(0, 200)),
            street("c", "Cstraat", at(-100, 100), at(100, 100)),
            street("b", "Bstraat", at(0, 200), at(200, 200)));

    List<LoopInstruction> instructions = walk(streets, at(0, 0), at(200, 200));

    assertEquals(List.of(TurnType.START, TurnType.RIGHT, TurnType.FINISH), turns(instructions));
  }

  @Test
  void testStraightIntoAStreetWithAnotherNameAndSlightBends() {
    List<StreetLines> streets =
        List.of(
            street("a", "Astraat", at(0, 0), at(0, 100)),
            street("d", "Dstraat", at(0, 100), at(0, 200)),
            street("e", "Estraat", at(0, 200), at(100, 300)));

    List<LoopInstruction> instructions = walk(streets, at(0, 0), at(100, 300));

    assertEquals(
        List.of(TurnType.START, TurnType.STRAIGHT, TurnType.SLIGHT_RIGHT, TurnType.FINISH),
        turns(instructions));
    assertEquals("Dstraat", instructions.get(1).streetName());
  }

  @Test
  void testTwoPointsOfOneCrossingBecomeOneTurn() {
    List<StreetLines> streets =
        List.of(
            street("a", "Astraat", at(0, 0), at(0, 200)),
            street("k", "Kort stukje", at(0, 200), at(6, 200)),
            street("b", "Bstraat", at(6, 200), at(200, 200)));

    List<LoopInstruction> instructions = walk(streets, at(0, 0), at(200, 200));

    assertEquals(List.of(TurnType.START, TurnType.RIGHT, TurnType.FINISH), turns(instructions));
    assertEquals("Bstraat", instructions.get(1).streetName());
  }

  @Test
  void testClassifiesAngles() {
    assertEquals(TurnType.STRAIGHT, TurnInstructions.classify(10));
    assertEquals(TurnType.SLIGHT_LEFT, TurnInstructions.classify(-40));
    assertEquals(TurnType.RIGHT, TurnInstructions.classify(95));
    assertEquals(TurnType.U_TURN, TurnInstructions.classify(-170));
    assertTrue(TurnInstructions.of(StreetGraph.of(List.of()), List.of(), Map.of()).isEmpty());
  }
}
