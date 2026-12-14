package be.stepire.scoreservice.service;

/** Rekenwerk met afstanden, gedeeld door de rekenklassen. */
public final class GeoMath {

  private static final double EARTH_RADIUS_METERS = 6_371_000;

  private GeoMath() {}

  /**
   * Afstand tussen twee punten op aarde in meter (haversine).
   *
   * @param lat1 breedtegraad punt 1
   * @param lon1 lengtegraad punt 1
   * @param lat2 breedtegraad punt 2
   * @param lon2 lengtegraad punt 2
   * @return afstand in meter
   */
  public static double haversine(double lat1, double lon1, double lat2, double lon2) {
    double dLat = Math.toRadians(lat2 - lat1);
    double dLon = Math.toRadians(lon2 - lon1);
    double h =
        Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2)
                * Math.sin(dLon / 2);
    return 2 * EARTH_RADIUS_METERS * Math.asin(Math.sqrt(h));
  }

  /**
   * Kortste afstand van punt p tot het lijnstuk a-b, alles in meter op een plat vlak.
   *
   * @param px x van het punt
   * @param py y van het punt
   * @param segment het lijnstuk als {x1, y1, x2, y2}
   * @return afstand in meter
   */
  public static double distanceToSegment(double px, double py, double[] segment) {
    double ax = segment[0];
    double ay = segment[1];
    double dx = segment[2] - ax;
    double dy = segment[3] - ay;
    double lengthSquared = dx * dx + dy * dy;
    double t = lengthSquared == 0 ? 0 : ((px - ax) * dx + (py - ay) * dy) / lengthSquared;
    t = Math.max(0, Math.min(1, t));
    return Math.hypot(px - (ax + t * dx), py - (ay + t * dy));
  }
}
