package be.stepire.weatherservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import be.stepire.weatherservice.exception.WeatherSourceException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Unit tests: één pixel lezen uit een OPERA-bestand. Het testbestand {@code opera-test.h5} is een
 * klein raster (10 x 10 pixels van 10 km) in hetzelfde ODIM-formaat als de echte beelden, gemaakt
 * met {@code src/test/resources/make_opera_test.py}. De linkerbovenhoek ligt op het middelpunt van
 * de projectie.
 */
class OperaFileReaderUnitTest {

  private static Path file;

  private final OperaFileReader reader = new OperaFileReader();

  @BeforeAll
  static void findTestFile() throws URISyntaxException {
    file = Path.of(OperaFileReaderUnitTest.class.getResource("/opera-test.h5").toURI());
  }

  /** Midden van pixel (rij, kolom), terugrekenen naar graden met een kleine benadering. */
  private static double[] latLonOf(int row, int column) {
    double metersPerDegreeLat = 111_250;
    double metersPerDegreeLon = 111_320 * Math.cos(Math.toRadians(51));
    double x = (column + 0.5) * 10_000;
    double y = -(row + 0.5) * 10_000;
    return new double[] {51 + y / metersPerDegreeLat, 5 + x / metersPerDegreeLon};
  }

  @Test
  void testReflectivityIsConvertedToDbz() {
    double[] wet = latLonOf(2, 3);
    double[] dry = latLonOf(1, 2);

    assertEquals(18.0, reader.dbzAt(file, wet[0], wet[1]), 0.001);
    assertEquals(-2.0, reader.dbzAt(file, dry[0], dry[1]), 0.001);
  }

  @Test
  void testUndetectMeansNothingSeen() {
    double[] empty = latLonOf(5, 5);

    assertEquals(Double.NEGATIVE_INFINITY, reader.dbzAt(file, empty[0], empty[1]));
  }

  @Test
  void testNodataAndOutsideAreRefused() {
    double[] noData = latLonOf(3, 3);

    assertThrows(WeatherSourceException.class, () -> reader.dbzAt(file, noData[0], noData[1]));
    assertThrows(WeatherSourceException.class, () -> reader.dbzAt(file, 52.0, 4.0));
  }
}
