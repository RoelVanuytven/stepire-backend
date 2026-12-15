package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.mapservice.dto.GeoBounds;
import be.stepire.mapservice.dto.GeoPoint;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests van het rekenwerk op de kaart. */
class GeometryCalculatorUnitTest {

  private final GeometryCalculator geometry = new GeometryCalculator();

  /** Een vierkant waarvan de zijden bewust door elkaar staan. */
  private static final List<List<GeoPoint>> SQUARE =
      List.of(
          List.of(new GeoPoint(5.2, 51.2), new GeoPoint(5.0, 51.2)),
          List.of(new GeoPoint(5.0, 51.1), new GeoPoint(5.2, 51.1)),
          List.of(new GeoPoint(5.0, 51.2), new GeoPoint(5.0, 51.1)),
          List.of(new GeoPoint(5.2, 51.1), new GeoPoint(5.2, 51.2)));

  @Test
  void testLengthOfOneHundredthDegreeLatitudeIsAbout1112Meters() {
    double length =
        geometry.lengthMeters(List.of(new GeoPoint(5.0, 51.00), new GeoPoint(5.0, 51.01)));

    assertEquals(1112, length, 1.0);
  }

  @Test
  void testLengthAddsAllSegments() {
    List<GeoPoint> line =
        List.of(new GeoPoint(5.0, 51.00), new GeoPoint(5.0, 51.01), new GeoPoint(5.0, 51.02));

    assertEquals(2224, geometry.lengthMeters(line), 2.0);
  }

  @Test
  void testLengthOfSinglePointIsZero() {
    assertEquals(0, geometry.lengthMeters(List.of(new GeoPoint(5.0, 51.0))));
  }

  @Test
  void testBoundsCoverAllLines() {
    GeoBounds bounds = geometry.bounds(SQUARE);

    assertEquals(new GeoBounds(5.0, 51.1, 5.2, 51.2), bounds);
    assertEquals(new GeoPoint(5.1, 51.15), roundedCenter(bounds));
  }

  @Test
  void testContainsPointInsideEvenWhenBoundaryPartsAreUnordered() {
    assertTrue(geometry.contains(SQUARE, new GeoPoint(5.1, 51.15)));
  }

  @Test
  void testContainsRejectsPointsOutside() {
    assertFalse(geometry.contains(SQUARE, new GeoPoint(5.3, 51.15)));
    assertFalse(geometry.contains(SQUARE, new GeoPoint(4.9, 51.15)));
    assertFalse(geometry.contains(SQUARE, new GeoPoint(5.1, 51.25)));
  }

  private GeoPoint roundedCenter(GeoBounds bounds) {
    GeoPoint center = bounds.center();
    return new GeoPoint(
        Math.round(center.lon() * 100) / 100.0, Math.round(center.lat() * 100) / 100.0);
  }

  @Test
  void testHalfwayPointIsMeasuredAlongTheLineNotTheMiddleCorner() {
    // Drie hoekpunten, maar het eerste stuk is veel langer: halverwege ligt op het eerste stuk.
    List<GeoPoint> line =
        List.of(new GeoPoint(5.0, 51.0), new GeoPoint(5.1, 51.0), new GeoPoint(5.1, 51.001));

    GeoPoint middle = new GeometryCalculator().halfwayPoint(line);

    assertEquals(51.0, middle.lat(), 1e-9);
    assertTrue(middle.lon() > 5.04 && middle.lon() < 5.06);
  }

  @Test
  void testHalfwayPointOfASinglePointIsThatPoint() {
    GeoPoint only = new GeoPoint(5.0, 51.0);

    assertEquals(only, new GeometryCalculator().halfwayPoint(List.of(only, only)));
  }

  @Test
  void testDistanceToLinesIsShortestDistanceToASegment() {
    List<List<GeoPoint>> border =
        List.of(List.of(new GeoPoint(5.0, 51.2), new GeoPoint(5.1, 51.2)));
    GeometryCalculator calculator = new GeometryCalculator();

    // 0,0003 graad breedte = ±33 m
    assertEquals(33.4, calculator.distanceToLinesMeters(border, new GeoPoint(5.05, 51.2003)), 0.5);
    assertEquals(0, calculator.distanceToLinesMeters(border, new GeoPoint(5.05, 51.2)), 1e-6);
    assertEquals(
        Double.MAX_VALUE, calculator.distanceToLinesMeters(List.of(), new GeoPoint(5, 51)));
  }
}
