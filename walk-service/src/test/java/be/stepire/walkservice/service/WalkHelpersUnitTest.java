package be.stepire.walkservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import be.stepire.walkservice.model.GpsPointValue;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.geo.GeoJsonLineString;

/** Unit tests van de naam, het spoor en de ruwe afstand. */
class WalkHelpersUnitTest {

  private static final Instant T = Instant.parse("2026-12-14T14:00:00Z");

  @Test
  void testNamerKeepsChosenNameTrimmed() {
    assertEquals("Avondwandeling", new WalkNamer().nameFor("  Avondwandeling ", T));
  }

  @Test
  void testNamerUsesDateInBelgium() {
    assertEquals("Wandeling van 14 december", new WalkNamer().nameFor(null, T));
    // 23:30 UTC op 31 december is al 1 januari in België.
    Instant newYear = Instant.parse("2026-12-31T23:30:00Z");
    assertEquals("Wandeling van 1 januari", new WalkNamer().nameFor(" ", newYear));
  }

  @Test
  void testTrackSkipsRepeatedPoints() {
    GeoJsonLineString track =
        new TrackBuilder().build(List.of(point(51.1, 5.1), point(51.1, 5.1), point(51.2, 5.2)));

    assertEquals(2, track.getCoordinates().size());
    assertEquals(5.1, track.getCoordinates().getFirst().getX());
    assertEquals(51.1, track.getCoordinates().getFirst().getY());
  }

  @Test
  void testTrackOfOneDistinctPointIsNull() {
    assertNull(new TrackBuilder().build(List.of(point(51.1, 5.1), point(51.1, 5.1))));
  }

  @Test
  void testDistanceOfOneHundredthDegreeLatitude() {
    int meters =
        new DistanceCalculator().distanceMeters(List.of(point(51.00, 5.0), point(51.01, 5.0)));

    assertEquals(1112, meters, 1);
  }

  private GpsPointValue point(double lat, double lon) {
    return new GpsPointValue(lat, lon, T, 5);
  }
}
