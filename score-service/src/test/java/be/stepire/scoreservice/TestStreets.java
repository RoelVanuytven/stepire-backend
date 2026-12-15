package be.stepire.scoreservice;

import be.stepire.scoreservice.dto.GpsPoint;
import be.stepire.scoreservice.dto.MapStreet;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Een verzonnen stukje dorp voor de tests, met sporen om erin te wandelen.
 *
 * <pre>
 *   Molenweg     ======================   (100 m ten noorden van de Kerkstraat)
 *
 *   Kerkstraat   ==========+===========   (202 m, west-oost)
 *                          |
 *                     Dorpsstraat         (noord-zuid, kruist de Kerkstraat in het midden)
 * </pre>
 */
public final class TestStreets {

  /** De gemeente van alle teststraten. */
  public static final String DORP = "dorp";

  /** Deelgemeente van de Kerkstraat en de Dorpsstraat. */
  public static final String CENTRUM = "dorp-centrum";

  /** Deelgemeente van de Molenweg. */
  public static final String MOLEN = "dorp-molen";

  /** Breedtegraad van de Kerkstraat. */
  public static final double KERK_LAT = 51.1700;

  /** Westelijk einde van de Kerkstraat en de Molenweg. */
  public static final double WEST = 5.1700;

  /** Oostelijk einde (0,0029 graden verder: 202 m). */
  public static final double EAST = 5.1729;

  /** Kerkstraat: 202 m, west-oost. */
  public static final MapStreet KERKSTRAAT =
      new MapStreet(
          "dorp-kerkstraat",
          "Kerkstraat",
          CENTRUM,
          DORP,
          202,
          List.of(line(WEST, KERK_LAT, EAST, KERK_LAT)));

  /** Molenweg: evenwijdig, 100 m noordelijker. */
  public static final MapStreet MOLENWEG =
      new MapStreet(
          "dorp-molenweg",
          "Molenweg",
          MOLEN,
          DORP,
          202,
          List.of(line(WEST, 51.1709, EAST, 51.1709)));

  /** Dorpsstraat: noord-zuid door het midden van de Kerkstraat. */
  public static final MapStreet DORPSSTRAAT =
      new MapStreet(
          "dorp-dorpsstraat",
          "Dorpsstraat",
          CENTRUM,
          DORP,
          222,
          List.of(line(5.1715, 51.1690, 5.1715, 51.1710)));

  /** Maandag 14 december 2026, 10:00 in België. */
  public static final Instant MONDAY = Instant.parse("2026-12-14T09:00:00Z");

  private TestStreets() {}

  /**
   * De drie straten.
   *
   * @return alle straten
   */
  public static List<MapStreet> all() {
    return List.of(KERKSTRAAT, MOLENWEG, DORPSSTRAAT);
  }

  /**
   * Een wandeling in een rechte lijn op wandeltempo: om de 5 seconden een punt, 7 m verder (5
   * km/u).
   *
   * @param fromLat begin, breedtegraad
   * @param fromLon begin, lengtegraad
   * @param toLat einde, breedtegraad
   * @param toLon einde, lengtegraad
   * @param start tijdstip van het eerste punt
   * @return de punten
   */
  public static List<GpsPoint> walk(
      double fromLat, double fromLon, double toLat, double toLon, Instant start) {
    double meters = Math.hypot((toLat - fromLat) * 111_195, (toLon - fromLon) * 69_760);
    int steps = Math.max(1, (int) Math.ceil(meters / 7));
    List<GpsPoint> points = new ArrayList<>();
    for (int i = 0; i <= steps; i++) {
      double t = (double) i / steps;
      points.add(
          new GpsPoint(
              fromLat + t * (toLat - fromLat),
              fromLon + t * (toLon - fromLon),
              start.plusSeconds(5L * i),
              5));
    }
    return points;
  }

  /**
   * De Kerkstraat van west naar oost.
   *
   * @param start tijdstip van het eerste punt
   * @return de punten
   */
  public static List<GpsPoint> kerkstraat(Instant start) {
    return walk(KERK_LAT, WEST, KERK_LAT, EAST, start);
  }

  /**
   * De Kerkstraat heen, terug en weer heen (3 doortochten).
   *
   * @param start tijdstip van het eerste punt
   * @return de punten
   */
  public static List<GpsPoint> kerkstraatThreeTimes(Instant start) {
    List<GpsPoint> points = new ArrayList<>(kerkstraat(start));
    Instant back = points.getLast().time().plusSeconds(5);
    points.addAll(walk(KERK_LAT, EAST, KERK_LAT, WEST, back));
    Instant again = points.getLast().time().plusSeconds(5);
    points.addAll(kerkstraat(again));
    return points;
  }

  private static List<List<Double>> line(double lon1, double lat1, double lon2, double lat2) {
    return List.of(List.of(lon1, lat1), List.of(lon2, lat2));
  }
}
