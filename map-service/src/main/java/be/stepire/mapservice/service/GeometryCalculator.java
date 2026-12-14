package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.GeoBounds;
import be.stepire.mapservice.dto.GeoPoint;
import java.util.List;
import org.springframework.stereotype.Component;

/** Rekenwerk op de kaart: afstanden, rechthoeken en "ligt dit punt binnen deze grens?". */
@Component
public class GeometryCalculator {

  private static final double EARTH_RADIUS_METERS = 6_371_000;

  /**
   * Lengte van een lijn in meter (haversine-formule: houdt rekening met de bolling van de aarde).
   *
   * @param line de punten van de lijn, in volgorde
   * @return de lengte in meter
   */
  public double lengthMeters(List<GeoPoint> line) {
    double total = 0;
    for (int i = 1; i < line.size(); i++) {
      total += distanceMeters(line.get(i - 1), line.get(i));
    }
    return total;
  }

  /**
   * Afstand tussen twee punten in meter.
   *
   * @param a eerste punt
   * @param b tweede punt
   * @return de afstand in meter
   */
  public double distanceMeters(GeoPoint a, GeoPoint b) {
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

  /**
   * De kleinste rechthoek rond een reeks lijnen.
   *
   * @param lines de lijnen (minstens één punt in totaal)
   * @return de rechthoek
   */
  public GeoBounds bounds(List<List<GeoPoint>> lines) {
    double minLon = Double.MAX_VALUE;
    double minLat = Double.MAX_VALUE;
    double maxLon = -Double.MAX_VALUE;
    double maxLat = -Double.MAX_VALUE;
    for (List<GeoPoint> line : lines) {
      for (GeoPoint point : line) {
        minLon = Math.min(minLon, point.lon());
        minLat = Math.min(minLat, point.lat());
        maxLon = Math.max(maxLon, point.lon());
        maxLat = Math.max(maxLat, point.lat());
      }
    }
    return new GeoBounds(minLon, minLat, maxLon, maxLat);
  }

  /**
   * Ligt het punt binnen de grens?
   *
   * <p>We trekken in gedachten een lijn van het punt naar het oosten en tellen hoe vaak ze de grens
   * kruist: oneven = binnen, even = buiten. Daarvoor hoeven de stukken van de grens niet in de
   * juiste volgorde te staan, en een enclave (gat) telt vanzelf correct mee.
   *
   * @param boundary de grens als losse stukken lijn
   * @param point het punt
   * @return true als het punt binnen de grens ligt
   */
  public boolean contains(List<List<GeoPoint>> boundary, GeoPoint point) {
    boolean inside = false;
    for (List<GeoPoint> part : boundary) {
      for (int i = 1; i < part.size(); i++) {
        if (crossesEastwardRay(part.get(i - 1), part.get(i), point)) {
          inside = !inside;
        }
      }
    }
    return inside;
  }

  private boolean crossesEastwardRay(GeoPoint a, GeoPoint b, GeoPoint point) {
    boolean straddles = (a.lat() > point.lat()) != (b.lat() > point.lat());
    if (!straddles) {
      return false;
    }
    double lonAtPointLat =
        a.lon() + (point.lat() - a.lat()) / (b.lat() - a.lat()) * (b.lon() - a.lon());
    return point.lon() < lonAtPointLat;
  }
}
