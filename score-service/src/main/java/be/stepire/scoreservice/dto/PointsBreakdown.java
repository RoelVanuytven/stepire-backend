package be.stepire.scoreservice.dto;

/**
 * Hoe de punten van een wandeling (of één straat) opgebouwd zijn. De delen samen zijn het totaal:
 * eerst de basispunten (1 punt per 10 m), dan wat de bonus voor een volledig gewandelde straat, de
 * bonus voor een nieuwe straat, de weerbonus en de groepsbonus er telkens bij doen, en ten slotte
 * de gouden straat en de schatkist.
 *
 * @param basePoints basispunten
 * @param fullStreetPoints extra voor een volledig gewandelde straat (+25%)
 * @param discoveryPoints extra voor een straat die je voor het eerst wandelt (×2)
 * @param weatherPoints extra van de weerbonus (×1,5)
 * @param treasurePoints de schatkist van vandaag (+50)
 * @param groupPoints extra van de groepsbonus (×1,2 tot ×1,5)
 * @param goldenPoints extra voor een gouden straat (×3)
 */
public record PointsBreakdown(
    int basePoints,
    int fullStreetPoints,
    int discoveryPoints,
    int weatherPoints,
    int treasurePoints,
    int groupPoints,
    int goldenPoints) {

  /** Geen punten. */
  public static final PointsBreakdown NONE = new PointsBreakdown(0, 0, 0, 0, 0, 0, 0);

  /**
   * Opbouw zonder gouden straat.
   *
   * @param basePoints basispunten
   * @param fullStreetPoints extra voor een volledige straat
   * @param discoveryPoints extra voor een nieuwe straat
   * @param weatherPoints extra van de weerbonus
   * @param treasurePoints schatkist
   * @param groupPoints groepsbonus
   */
  public PointsBreakdown(
      int basePoints,
      int fullStreetPoints,
      int discoveryPoints,
      int weatherPoints,
      int treasurePoints,
      int groupPoints) {
    this(
        basePoints,
        fullStreetPoints,
        discoveryPoints,
        weatherPoints,
        treasurePoints,
        groupPoints,
        0);
  }

  /**
   * Opbouw zonder schatkist.
   *
   * @param basePoints basispunten
   * @param fullStreetPoints extra voor een volledige straat
   * @param discoveryPoints extra voor een nieuwe straat
   * @param weatherPoints extra van de weerbonus
   */
  public PointsBreakdown(
      int basePoints, int fullStreetPoints, int discoveryPoints, int weatherPoints) {
    this(basePoints, fullStreetPoints, discoveryPoints, weatherPoints, 0, 0, 0);
  }

  /**
   * Dezelfde opbouw met schatkistpunten erbij.
   *
   * @param points punten van de schatkist
   * @return nieuwe opbouw
   */
  public PointsBreakdown withTreasure(int points) {
    return new PointsBreakdown(
        basePoints,
        fullStreetPoints,
        discoveryPoints,
        weatherPoints,
        treasurePoints + points,
        groupPoints,
        goldenPoints);
  }

  /**
   * Dezelfde opbouw met punten van een gouden straat erbij.
   *
   * @param points extra punten
   * @return nieuwe opbouw
   */
  public PointsBreakdown withGolden(int points) {
    return new PointsBreakdown(
        basePoints,
        fullStreetPoints,
        discoveryPoints,
        weatherPoints,
        treasurePoints,
        groupPoints,
        goldenPoints + points);
  }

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
        weatherPoints + other.weatherPoints,
        treasurePoints + other.treasurePoints,
        groupPoints + other.groupPoints,
        goldenPoints + other.goldenPoints);
  }

  /**
   * Het totaal.
   *
   * @return alle delen samen
   */
  public int total() {
    return basePoints
        + fullStreetPoints
        + discoveryPoints
        + weatherPoints
        + treasurePoints
        + groupPoints
        + goldenPoints;
  }
}
