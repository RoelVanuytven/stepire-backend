package be.stepire.weatherservice.service;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * De Lambert-projectie met gelijke oppervlakte (LAEA), waarin de Europese radarbeelden van OPERA
 * getekend zijn. Rekent een lengte- en breedtegraad om naar meter in het raster.
 *
 * <p>Formules voor de ellipsoïde uit J.P. Snyder, <em>Map Projections: A Working Manual</em> (USGS,
 * 1987), hoofdstuk 24. Werkt ook voor een bol (excentriciteit 0).
 */
public final class LaeaProjection {

  private static final double WGS84_A = 6378137.0;
  private static final double WGS84_RF = 298.257223563;
  private static final double GRS80_RF = 298.257222101;

  private final double a;
  private final double e;
  private final double lon0;
  private final double falseEasting;
  private final double falseNorthing;
  private final double qp;
  private final double rq;
  private final double d;
  private final double sinBeta1;
  private final double cosBeta1;

  /**
   * Maakt de projectie.
   *
   * @param a halve lange as in meter
   * @param e excentriciteit (0 = bol)
   * @param lat0Degrees breedtegraad van het middelpunt
   * @param lon0Degrees lengtegraad van het middelpunt
   * @param falseEasting x van het middelpunt
   * @param falseNorthing y van het middelpunt
   */
  public LaeaProjection(
      double a,
      double e,
      double lat0Degrees,
      double lon0Degrees,
      double falseEasting,
      double falseNorthing) {
    this.a = a;
    this.e = e;
    this.lon0 = Math.toRadians(lon0Degrees);
    this.falseEasting = falseEasting;
    this.falseNorthing = falseNorthing;
    double phi1 = Math.toRadians(lat0Degrees);
    this.qp = q(Math.PI / 2);
    this.rq = a * Math.sqrt(qp / 2);
    double beta1 = Math.asin(q(phi1) / qp);
    this.sinBeta1 = Math.sin(beta1);
    this.cosBeta1 = Math.cos(beta1);
    double m1 = Math.cos(phi1) / Math.sqrt(1 - e * e * Math.sin(phi1) * Math.sin(phi1));
    this.d = a * m1 / (rq * cosBeta1);
  }

  /**
   * Maakt de projectie uit een PROJ-tekst, bv. {@code +proj=laea +lat_0=55 +lon_0=10 +x_0=1950000
   * +y_0=-2100000 +ellps=WGS84}.
   *
   * @param projdef de tekst uit het radarbestand
   * @return de projectie
   * @throws IllegalArgumentException als het geen LAEA is
   */
  public static LaeaProjection parse(String projdef) {
    Map<String, String> parts = new HashMap<>();
    for (String token : projdef.trim().split("\\s+")) {
      String clean = token.startsWith("+") ? token.substring(1) : token;
      String[] keyValue = clean.split("=", 2);
      parts.put(keyValue[0].toLowerCase(Locale.ROOT), keyValue.length > 1 ? keyValue[1] : "");
    }
    if (!"laea".equals(parts.get("proj"))) {
      throw new IllegalArgumentException("Geen LAEA-projectie: " + projdef);
    }
    double a = parts.containsKey("r") ? number(parts, "r", WGS84_A) : number(parts, "a", WGS84_A);
    double flattening = flattening(parts, a);
    double e = Math.sqrt(2 * flattening - flattening * flattening);
    return new LaeaProjection(
        a,
        e,
        number(parts, "lat_0", 0),
        number(parts, "lon_0", 0),
        number(parts, "x_0", 0),
        number(parts, "y_0", 0));
  }

  /**
   * Rekent een plaats om naar x en y in meter.
   *
   * @param lonDegrees lengtegraad
   * @param latDegrees breedtegraad
   * @return {x, y}
   */
  public double[] forward(double lonDegrees, double latDegrees) {
    double phi = Math.toRadians(latDegrees);
    double dLon = Math.toRadians(lonDegrees) - lon0;
    double beta = Math.asin(q(phi) / qp);
    double sinBeta = Math.sin(beta);
    double cosBeta = Math.cos(beta);
    double b = rq * Math.sqrt(2 / (1 + sinBeta1 * sinBeta + cosBeta1 * cosBeta * Math.cos(dLon)));
    double x = b * d * cosBeta * Math.sin(dLon);
    double y = (b / d) * (cosBeta1 * sinBeta - sinBeta1 * cosBeta * Math.cos(dLon));
    return new double[] {x + falseEasting, y + falseNorthing};
  }

  private double q(double phi) {
    double sin = Math.sin(phi);
    if (e == 0) {
      return 2 * sin;
    }
    double es = e * sin;
    return (1 - e * e) * (sin / (1 - es * es) - (1 / (2 * e)) * Math.log((1 - es) / (1 + es)));
  }

  private static double flattening(Map<String, String> parts, double a) {
    if (parts.containsKey("rf")) {
      return 1 / number(parts, "rf", WGS84_RF);
    }
    if (parts.containsKey("b")) {
      return (a - number(parts, "b", a)) / a;
    }
    if (parts.containsKey("r") || (parts.containsKey("a") && !parts.containsKey("ellps"))) {
      return 0;
    }
    return "GRS80".equalsIgnoreCase(parts.get("ellps")) ? 1 / GRS80_RF : 1 / WGS84_RF;
  }

  private static double number(Map<String, String> parts, String key, double fallback) {
    String value = parts.get(key);
    return value == null || value.isBlank() ? fallback : Double.parseDouble(value);
  }
}
