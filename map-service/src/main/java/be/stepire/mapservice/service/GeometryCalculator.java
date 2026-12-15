package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.GeoBounds;
import be.stepire.mapservice.dto.GeoPoint;
import java.util.List;
import org.springframework.stereotype.Component;

/** Rekenwerk op de kaart: afstanden, rechthoeken en "ligt dit punt binnen deze grens?". */
@Component
public class GeometryCalculator {

  private static final double EARTH_RADIUS_METERS = 6_371_000;

  /** Meter per graad breedte (gemiddeld). */
  private static final double METERS_PER_DEGREE_LAT = 111_195;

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

  /**
   * Het punt halverwege een lijn, gemeten langs de lijn (niet het middelste hoekpunt).
   *
   * <p>Beslist sinds 0.17.0 bij welke gemeente een weg hoort: een weg die over de grens loopt,
   * hoort bij de gemeente waar zijn midden ligt.
   *
   * @param line de punten van de lijn (minstens één)
   * @return het punt halverwege
   */
  public GeoPoint halfwayPoint(List<GeoPoint> line) {
    double half = lengthMeters(line) / 2;
    double walked = 0;
    for (int i = 1; i < line.size(); i++) {
      GeoPoint a = line.get(i - 1);
      GeoPoint b = line.get(i);
      double piece = distanceMeters(a, b);
      if (piece > 0 && walked + piece >= half) {
        double t = (half - walked) / piece;
        return new GeoPoint(a.lon() + t * (b.lon() - a.lon()), a.lat() + t * (b.lat() - a.lat()));
      }
      walked += piece;
    }
    return line.getFirst();
  }

  /**
   * Kortste afstand van een punt tot een reeks lijnen (bv. een gemeentegrens), in meter.
   *
   * <p>Rekent in een vlak rond het punt; op de afstanden waar het om gaat (enkele meters tot
   * kilometers) is dat nauwkeurig genoeg.
   *
   * @param lines de lijnen
   * @param point het punt
   * @return de afstand, of {@link Double#MAX_VALUE} zonder lijnen
   */
  public double distanceToLinesMeters(List<List<GeoPoint>> lines, GeoPoint point) {
    double metersPerLon = METERS_PER_DEGREE_LAT * Math.cos(Math.toRadians(point.lat()));
    double best = Double.MAX_VALUE;
    for (List<GeoPoint> line : lines) {
      for (int i = 1; i < line.size(); i++) {
        double ax = (line.get(i - 1).lon() - point.lon()) * metersPerLon;
        double ay = (line.get(i - 1).lat() - point.lat()) * METERS_PER_DEGREE_LAT;
        double bx = (line.get(i).lon() - point.lon()) * metersPerLon;
        double by = (line.get(i).lat() - point.lat()) * METERS_PER_DEGREE_LAT;
        best = Math.min(best, distanceToOrigin(ax, ay, bx, by));
      }
    }
    return best;
  }

  /** Afstand van (0, 0) tot het lijnstuk a-b. */
  private double distanceToOrigin(double ax, double ay, double bx, double by) {
    double dx = bx - ax;
    double dy = by - ay;
    double lengthSquared = dx * dx + dy * dy;
    double t = lengthSquared == 0 ? 0 : Math.clamp(-(ax * dx + ay * dy) / lengthSquared, 0, 1);
    return Math.hypot(ax + t * dx, ay + t * dy);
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
