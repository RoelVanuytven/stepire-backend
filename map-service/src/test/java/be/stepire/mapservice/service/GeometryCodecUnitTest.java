package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import be.stepire.mapservice.dto.GeoPoint;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests van het schrijven van lijnen als JSON. */
class GeometryCodecUnitTest {

  private final GeometryCodec codec = new GeometryCodec();

  @Test
  void testEncodeWritesLinesOfLonLatPairsWithFiveDecimals() {
    List<List<GeoPoint>> lines =
        List.of(
            List.of(new GeoPoint(5.1234567, 51.2), new GeoPoint(5.2, 51.3)),
            List.of(new GeoPoint(5.5, 51.5), new GeoPoint(5.6, 51.6)));

    String json = codec.encode(lines);

    assertEquals(
        "[[[5.12346,51.20000],[5.20000,51.30000]],[[5.50000,51.50000],[5.60000,51.60000]]]", json);
  }

  @Test
  void testEncodeOfNoLinesIsEmptyList() {
    assertEquals("[]", codec.encode(List.of()));
  }
}
