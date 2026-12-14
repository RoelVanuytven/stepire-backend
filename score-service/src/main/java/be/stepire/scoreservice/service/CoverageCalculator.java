package be.stepire.scoreservice.service;

import be.stepire.scoreservice.config.ScoreRules;
import be.stepire.scoreservice.dto.ProjectedStreet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Berekent welk deel van een straat bewandeld is, voor de bonus "volledige straat".
 *
 * <p>We delen de straat in stukjes van 10 meter. Een stukje telt als bewandeld als het midden ervan
 * binnen 20 meter van het spoor ligt.
 */
@Component
@RequiredArgsConstructor
public class CoverageCalculator {

  private final ScoreRules rules;

  /**
   * Deel van de straat dat bewandeld is.
   *
   * @param street de straat in meter
   * @param track de stukken spoor in meter, elk als {x1, y1, x2, y2}
   * @return een getal van 0 (niets) tot 1 (alles)
   */
  public double coverage(ProjectedStreet street, List<double[]> track) {
    int total = 0;
    int covered = 0;
    for (double[] line : street.segments()) {
      double length = Math.hypot(line[2] - line[0], line[3] - line[1]);
      int buckets = Math.max(1, (int) Math.ceil(length / rules.bucketMeters()));
      for (int k = 0; k < buckets; k++) {
        double t = (k + 0.5) / buckets;
        double x = line[0] + t * (line[2] - line[0]);
        double y = line[1] + t * (line[3] - line[1]);
        total++;
        if (nearTrack(x, y, track)) {
          covered++;
        }
      }
    }
    return total == 0 ? 0 : (double) covered / total;
  }

  private boolean nearTrack(double x, double y, List<double[]> track) {
    for (double[] segment : track) {
      if (GeoMath.distanceToSegment(x, y, segment) <= rules.matchDistanceMeters()) {
        return true;
      }
    }
    return false;
  }
}
