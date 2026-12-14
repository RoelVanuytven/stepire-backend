package be.stepire.scoreservice.service;

import be.stepire.scoreservice.config.ScoreRules;
import be.stepire.scoreservice.dto.CleanTrack;
import be.stepire.scoreservice.dto.GpsPoint;
import be.stepire.scoreservice.dto.TrackSegment;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Haalt uit het ruwe spoor de stukken die meetellen. Dit is de bescherming tegen valsspelen.
 *
 * <ol>
 *   <li>Punten met een nauwkeurigheid slechter dan 25 m vallen weg.
 *   <li>De rest wordt op tijd gesorteerd.
 *   <li>Een stuk tussen twee punten telt niet als het een sprong is (meer dan 100 m) of te snel
 *       gaat (meer dan 12 km/u: fiets, auto). Het volgende stuk begint gewoon opnieuw.
 * </ol>
 */
@Component
@RequiredArgsConstructor
public class TrackCleaner {

  private final ScoreRules rules;

  /**
   * Filtert het spoor.
   *
   * @param points de ruwe GPS-punten
   * @return de stukken die meetellen en hun totale lengte
   */
  public CleanTrack clean(List<GpsPoint> points) {
    List<GpsPoint> usable =
        points.stream()
            .filter(p -> p.accuracyMeters() <= rules.maxAccuracyMeters())
            .filter(p -> Double.isFinite(p.lat()) && Double.isFinite(p.lon()))
            .sorted(Comparator.comparing(GpsPoint::time))
            .toList();
    List<TrackSegment> segments = new ArrayList<>();
    double distance = 0;
    GpsPoint previous = null;
    for (GpsPoint point : usable) {
      if (previous == null) {
        previous = point;
        continue;
      }
      double meters = GeoMath.haversine(previous.lat(), previous.lon(), point.lat(), point.lon());
      double seconds = Duration.between(previous.time(), point.time()).toMillis() / 1000.0;
      if (seconds <= 0 && meters > 0) {
        // Twee plaatsen op hetzelfde moment kan niet: dit punt negeren.
        continue;
      }
      if (meters > 0 && meters <= rules.maxJumpMeters() && !tooFast(meters, seconds)) {
        segments.add(new TrackSegment(previous, point, meters));
        distance += meters;
      }
      previous = point;
    }
    return new CleanTrack(segments, distance);
  }

  private boolean tooFast(double meters, double seconds) {
    double kmh = meters / seconds * 3.6;
    return kmh > rules.maxSpeedKmh();
  }
}
