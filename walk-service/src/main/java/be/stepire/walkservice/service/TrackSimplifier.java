package be.stepire.walkservice.service;

import be.stepire.walkservice.model.GpsPointValue;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Kort een GPS-spoor in met het algoritme van Douglas-Peucker.
 *
 * <p>Een punt blijft enkel als het spoor zonder dat punt meer dan de speling (bv. 3 m) zou
 * afwijken. Een rechte straat houdt zo enkel haar begin en einde over; in een bocht blijven een
 * paar punten. Het spoor op de kaart ziet er hetzelfde uit, maar telt 10 tot 50 keer minder punten.
 * Werkt zonder recursie (een stapel), zodat ook 20.000 punten veilig zijn.
 */
@Component
public class TrackSimplifier {

  private static final double METERS_PER_DEGREE_LAT = 111_195;

  /**
   * Houdt enkel de punten die de vorm van het spoor bepalen.
   *
   * @param points de punten in volgorde (eerste en laatste blijven altijd)
   * @param toleranceMeters hoeveel het ingekorte spoor hoogstens mag afwijken
   * @return de overblijvende punten, in volgorde
   */
  public List<GpsPointValue> simplify(List<GpsPointValue> points, double toleranceMeters) {
    if (points.size() <= 2) {
      return List.copyOf(points);
    }
    double metersPerLon = METERS_PER_DEGREE_LAT * Math.cos(Math.toRadians(points.getFirst().lat()));
    boolean[] keep = new boolean[points.size()];
    keep[0] = true;
    keep[points.size() - 1] = true;
    Deque<int[]> stack = new ArrayDeque<>();
    stack.push(new int[] {0, points.size() - 1});
    while (!stack.isEmpty()) {
      int[] range = stack.pop();
      int farthest = -1;
      double farthestDistance = toleranceMeters;
      for (int i = range[0] + 1; i < range[1]; i++) {
        double distance =
            distanceToSegment(
                points.get(i), points.get(range[0]), points.get(range[1]), metersPerLon);
        if (distance > farthestDistance) {
          farthest = i;
          farthestDistance = distance;
        }
      }
      if (farthest >= 0) {
        keep[farthest] = true;
        stack.push(new int[] {range[0], farthest});
        stack.push(new int[] {farthest, range[1]});
      }
    }
    List<GpsPointValue> kept = new ArrayList<>();
    for (int i = 0; i < points.size(); i++) {
      if (keep[i]) {
        kept.add(points.get(i));
      }
    }
    return kept;
  }

  /** Afstand in meter van p tot het lijnstuk a-b (in een vlak rond a). */
  private double distanceToSegment(
      GpsPointValue p, GpsPointValue a, GpsPointValue b, double metersPerLon) {
    double px = (p.lon() - a.lon()) * metersPerLon;
    double py = (p.lat() - a.lat()) * METERS_PER_DEGREE_LAT;
    double bx = (b.lon() - a.lon()) * metersPerLon;
    double by = (b.lat() - a.lat()) * METERS_PER_DEGREE_LAT;
    double lengthSquared = bx * bx + by * by;
    double t = lengthSquared == 0 ? 0 : Math.clamp((px * bx + py * by) / lengthSquared, 0, 1);
    return Math.hypot(px - t * bx, py - t * by);
  }
}
