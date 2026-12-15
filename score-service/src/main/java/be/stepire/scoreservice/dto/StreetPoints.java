package be.stepire.scoreservice.dto;

/**
 * De punten voor één straat in één wandeling, met hun opbouw. Basispunten + de extra's van elke
 * bonus geven samen precies {@code points}.
 *
 * @param points de punten
 * @param countedMeters meters die meetelden (gaan af van het budget van vandaag)
 * @param breakdown opbouw: basis, volledig gewandeld, ontdekken en weer
 */
public record StreetPoints(int points, int countedMeters, PointsBreakdown breakdown) {

  /** Geen punten. */
  public static final StreetPoints NONE = new StreetPoints(0, 0, PointsBreakdown.NONE);
}
