package be.stepire.weatherservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import be.stepire.weatherservice.dto.TilePixel;
import org.junit.jupiter.api.Test;

/** Unit tests: van plaats naar tegel en pixel. */
class TileMathUnitTest {

  private final TileMath tileMath = new TileMath();

  @Test
  void testBalenOnZoom8() {
    // Balen (51,17 N; 5,17 O) ligt op zoom 8 in tegel 131/85.
    TilePixel pixel = tileMath.pixelOf(51.17, 5.17, 8);

    assertEquals(new TilePixel(8, 131, 85, 173, 130), pixel);
  }

  @Test
  void testOriginIsTopLeftOfTheMiddleTile() {
    assertEquals(new TilePixel(1, 1, 1, 0, 0), tileMath.pixelOf(0, 0, 1));
  }
}
