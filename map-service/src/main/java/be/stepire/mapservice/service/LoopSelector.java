package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.PlannedLoop;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.springframework.stereotype.Component;

/**
 * Lusplanner op punten ("minstens zoveel punten"): welke lengtes we proberen en welke lussen we
 * teruggeven. Lussen die het doel halen gaan voor, de kortste eerst; haalt geen enkele lus het, dan
 * de lussen met de meeste punten (de app toont dan hoeveel er ontbreekt).
 */
@Component
public class LoopSelector {

  /** Kortste lus, in meter. */
  static final double MIN_METERS = 500;

  /** Langste lus, in meter. */
  static final double MAX_METERS = 15_000;

  /** Laagste puntendoel. */
  static final int MIN_POINTS = 10;

  /** Hoogste puntendoel. */
  static final int MAX_POINTS = 3000;

  /** Zoveel lengtes proberen we voor een puntendoel. */
  static final int STEPS = 5;

  /** Op zijn best: 10 m = 2,5 punten (nieuwe straat, volledig gewandeld). */
  private static final double BEST_METERS_PER_POINT = 4;

  /** Op zijn slechtst: 10 m = 1 punt, met 30% marge voor omwegen. */
  private static final double WORST_METERS_PER_POINT = 13;

  /**
   * De lengtes die we proberen voor een puntendoel: van de kortste lus die het op zijn best haalt
   * tot de langste die het zeker haalt, gelijk verdeeld.
   *
   * @param minPoints het puntendoel
   * @return lengtes in meter, van kort naar lang
   */
  public List<Double> lengthsFor(int minPoints) {
    double low = clamp(minPoints * BEST_METERS_PER_POINT, MIN_METERS, MAX_METERS);
    double high = clamp(minPoints * WORST_METERS_PER_POINT, low, MAX_METERS);
    List<Double> lengths = new ArrayList<>();
    for (int i = 0; i < STEPS; i++) {
      double length = low + (high - low) * i / (STEPS - 1);
      if (!lengths.contains(length)) {
        lengths.add(length);
      }
    }
    return lengths;
  }

  /**
   * Kiest hoogstens 3 lussen uit alle kandidaten voor een puntendoel.
   *
   * @param candidates de lussen van alle geprobeerde lengtes (dubbels mogen)
   * @param minPoints het puntendoel
   * @return de kortste lussen die het doel halen, of anders de lussen met de meeste punten
   */
  public List<PlannedLoop> forPoints(List<PlannedLoop> candidates, int minPoints) {
    Map<String, PlannedLoop> unique = new LinkedHashMap<>();
    for (PlannedLoop loop : candidates) {
      unique.putIfAbsent(key(loop), loop);
    }
    List<PlannedLoop> reaching =
        unique.values().stream()
            .filter(loop -> loop.expectedPoints() >= minPoints)
            .sorted(
                Comparator.comparingInt(PlannedLoop::lengthMeters)
                    .thenComparing(Comparator.comparingInt(PlannedLoop::expectedPoints).reversed()))
            .limit(LoopPlanner.BEST)
            .toList();
    if (!reaching.isEmpty()) {
      return reaching;
    }
    return unique.values().stream()
        .sorted(
            Comparator.comparingInt(PlannedLoop::expectedPoints)
                .reversed()
                .thenComparingInt(PlannedLoop::lengthMeters))
        .limit(LoopPlanner.BEST)
        .toList();
  }

  private static String key(PlannedLoop loop) {
    return new TreeSet<>(loop.streetNames()) + "/" + loop.lengthMeters() / 100;
  }

  private static double clamp(double value, double min, double max) {
    return Math.max(min, Math.min(max, value));
  }
}
