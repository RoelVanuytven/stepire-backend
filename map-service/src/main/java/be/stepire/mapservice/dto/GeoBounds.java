package be.stepire.mapservice.dto;

/**
 * Een rechthoek op de kaart.
 *
 * @param minLon westelijke rand
 * @param minLat zuidelijke rand
 * @param maxLon oostelijke rand
 * @param maxLat noordelijke rand
 */
public record GeoBounds(double minLon, double minLat, double maxLon, double maxLat) {

  /**
   * Het midden van de rechthoek.
   *
   * @return het middelpunt
   */
  public GeoPoint center() {
    return new GeoPoint((minLon + maxLon) / 2, (minLat + maxLat) / 2);
  }
}
