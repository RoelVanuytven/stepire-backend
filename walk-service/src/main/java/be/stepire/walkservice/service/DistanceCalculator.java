package be.stepire.walkservice.service;

import be.stepire.walkservice.model.GpsPointValue;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Ruwe afstand van een spoor in meter. Die tonen we zolang de score-service de afstand die meetelt
 * nog niet berekend heeft.
 */
@Component
public class DistanceCalculator {

  private static final double EARTH_RADIUS_METERS = 6_371_000;

  /**
   * Som van de afstanden tussen opeenvolgende punten (haversine-formule).
   *
   * @param points de punten in volgorde
   * @return de afstand in meter, afgerond
   */
  public int distanceMeters(List<GpsPointValue> points) {
    double total = 0;
    for (int i = 1; i < points.size(); i++) {
      total += distance(points.get(i - 1), points.get(i));
    }
    return (int) Math.round(total);
  }

  private double distance(GpsPointValue a, GpsPointValue b) {
    double dLat = Math.toRadians(b.lat() - a.lat());
    double dLon = Math.toRadians(b.lon() - a.lon());
    double h =
        Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(a.lat()))
                * Math.cos(Math.toRadians(b.lat()))
                * Math.sin(dLon / 2)
                * Math.sin(dLon / 2);
    return 2 * EARTH_RADIUS_METERS * Math.asin(Math.sqrt(h));
  }
}
