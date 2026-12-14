package be.stepire.scoreservice.dto;

/**
 * Zet lengte- en breedtegraden om naar meters op een plat vlak rond een vast punt.
 *
 * <p>Op een paar kilometer is de aarde zo goed als plat. Met meters rekent het veel eenvoudiger: de
 * afstand tussen twee punten is dan gewoon Pythagoras.
 *
 * @param lat0 breedtegraad van het middelpunt
 * @param lon0 lengtegraad van het middelpunt
 */
public record LocalProjection(double lat0, double lon0) {

  private static final double EARTH_RADIUS_METERS = 6_371_000;

  /**
   * Meters naar het oosten.
   *
   * @param lon lengtegraad
   * @return x in meter
   */
  public double x(double lon) {
    return EARTH_RADIUS_METERS * Math.toRadians(lon - lon0) * Math.cos(Math.toRadians(lat0));
  }

  /**
   * Meters naar het noorden.
   *
   * @param lat breedtegraad
   * @return y in meter
   */
  public double y(double lat) {
    return EARTH_RADIUS_METERS * Math.toRadians(lat - lat0);
  }
}
