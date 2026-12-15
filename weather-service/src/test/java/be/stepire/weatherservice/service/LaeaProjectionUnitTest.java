package be.stepire.weatherservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Unit tests: de LAEA-projectie van de OPERA-radarbeelden. */
class LaeaProjectionUnitTest {

  @Test
  void testSnyderNumericalExampleOnTheEllipsoid() {
    // Snyder (1987), voorbeeld bij hoofdstuk 24: Clarke 1866, middelpunt 40 N / 100 W,
    // punt 30 N / 110 W -> x = -965 932,1 m; y = -1 056 814,9 m.
    double a = 6378206.4;
    double e = Math.sqrt(0.00676866);
    LaeaProjection projection = new LaeaProjection(a, e, 40, -100, 0, 0);

    double[] xy = projection.forward(-110, 30);

    assertEquals(-965_932.1, xy[0], 1.0);
    assertEquals(-1_056_814.9, xy[1], 1.0);
  }

  @Test
  void testCentreGoesToFalseEastingAndNorthing() {
    LaeaProjection etrs =
        LaeaProjection.parse(
            "+proj=laea +lat_0=52 +lon_0=10 +x_0=4321000 +y_0=3210000 +ellps=GRS80 +units=m");

    double[] xy = etrs.forward(10, 52);

    assertEquals(4_321_000, xy[0], 0.001);
    assertEquals(3_210_000, xy[1], 0.001);
  }

  @Test
  void testEastIsPositiveAndSymmetric() {
    LaeaProjection projection = LaeaProjection.parse("+proj=laea +lat_0=55 +lon_0=10 +ellps=WGS84");

    double[] east = projection.forward(15, 55);
    double[] west = projection.forward(5, 55);

    assertEquals(east[0], -west[0], 0.001);
    assertEquals(east[1], west[1], 0.001);
  }

  @Test
  void testOtherProjectionIsRefused() {
    assertThrows(
        IllegalArgumentException.class, () -> LaeaProjection.parse("+proj=stere +lat_0=90"));
  }
}
