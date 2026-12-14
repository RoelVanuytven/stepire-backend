package be.stepire.scoreservice.service;

import be.stepire.scoreservice.config.ScoreRules;
import be.stepire.scoreservice.dto.LocalProjection;
import be.stepire.scoreservice.dto.ProjectedStreet;
import be.stepire.scoreservice.dto.TrackSegment;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Koppelt het spoor aan straten: hoeveel meter wandelde de speler in elke straat?
 *
 * <p>Om de 5 meter langs elk stuk spoor kijken we welke straat het dichtst ligt. Ligt die binnen 20
 * meter, dan krijgt die straat die 5 meter. Zo telt een kruispunt niet dubbel, en krijgt een straat
 * waar je enkel naast liep geen punten.
 */
@Component
@RequiredArgsConstructor
public class StreetMatcher {

  private final ScoreRules rules;

  /**
   * Gewandelde meters per straat.
   *
   * @param segments de stukken spoor die meetellen
   * @param streets de straten in de buurt, in meter
   * @param projection het vlak waarin de straten staan
   * @return meters per streetId (enkel straten met meer dan 0 meter)
   */
  public Map<String, Double> walkedMeters(
      List<TrackSegment> segments, List<ProjectedStreet> streets, LocalProjection projection) {
    Map<String, Double> walked = new HashMap<>();
    for (TrackSegment segment : segments) {
      double x1 = projection.x(segment.from().lon());
      double y1 = projection.y(segment.from().lat());
      double x2 = projection.x(segment.to().lon());
      double y2 = projection.y(segment.to().lat());
      int samples = Math.max(1, (int) Math.ceil(segment.lengthMeters() / rules.sampleMeters()));
      double share = segment.lengthMeters() / samples;
      for (int k = 0; k < samples; k++) {
        double t = (k + 0.5) / samples;
        String streetId = nearestStreet(x1 + t * (x2 - x1), y1 + t * (y2 - y1), streets);
        if (streetId != null) {
          walked.merge(streetId, share, Double::sum);
        }
      }
    }
    return walked;
  }

  /** De dichtste straat binnen de toegelaten afstand, of null. */
  private String nearestStreet(double x, double y, List<ProjectedStreet> streets) {
    double limit = rules.matchDistanceMeters();
    String best = null;
    double bestDistance = limit;
    for (ProjectedStreet street : streets) {
      boolean nearBox =
          x >= street.minX() - limit
              && x <= street.maxX() + limit
              && y >= street.minY() - limit
              && y <= street.maxY() + limit;
      if (!nearBox) {
        continue;
      }
      for (double[] line : street.segments()) {
        double distance = GeoMath.distanceToSegment(x, y, line);
        if (distance <= bestDistance) {
          bestDistance = distance;
          best = street.street().streetId();
        }
      }
    }
    return best;
  }
}
