package be.stepire.scoreservice.dto;

/**
 * Hoe de punten van een wandeling (of één straat) opgebouwd zijn. De vier delen samen zijn het
 * totaal: eerst de basispunten (1 punt per 10 m), dan wat de bonus voor een volledig gewandelde
 * straat, de bonus voor een nieuwe straat en de weerbonus er telkens bij doen.
 *
 * @param basePoints basispunten
 * @param fullStreetPoints extra voor een volledig gewandelde straat (+25%)
 * @param discoveryPoints extra voor een straat die je voor het eerst wandelt (×2)
 * @param weatherPoints extra van de weerbonus (×1,5)
 */
public record PointsBreakdown(
    int basePoints, int fullStreetPoints, int discoveryPoints, int weatherPoints) {

  /** Geen punten. */
  public static final PointsBreakdown NONE = new PointsBreakdown(0, 0, 0, 0);

  /**
   * Telt twee opbouwen bij elkaar op.
   *
   * @param other de andere opbouw
   * @return de som
   */
  public PointsBreakdown plus(PointsBreakdown other) {
    return new PointsBreakdown(
        basePoints + other.basePoints,
        fullStreetPoints + other.fullStreetPoints,
        discoveryPoints + other.discoveryPoints,
        weatherPoints + other.weatherPoints);
  }

  /**
   * Het totaal.
   *
   * @return alle delen samen
   */
  public int total() {
    return basePoints + fullStreetPoints + discoveryPoints + weatherPoints;
  }
}
