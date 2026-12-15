package be.stepire.scoreservice.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Hoe de punten van een wandeling (of één straat) opgebouwd zijn. De delen samen zijn het totaal:
 * eerst de basispunten (1 punt per 10 m), dan wat de bonus voor een volledig gewandelde straat, de
 * bonus voor een nieuwe straat, de weerbonus en de groepsbonus er telkens bij doen, en ten slotte
 * de gouden of jarige straat en de schatkist.
 *
 * @param basePoints basispunten
 * @param fullStreetPoints extra voor een volledig gewandelde straat (+25%)
 * @param discoveryPoints extra voor een straat die je voor het eerst wandelt (×2)
 * @param weatherPoints extra van de weerbonus (×1,5)
 * @param treasurePoints de schatkist van vandaag (+50)
 * @param groupPoints extra van de groepsbonus (×1,2 tot ×1,5)
 * @param goldenPoints extra voor een gouden straat (×3)
 * @param birthdayPoints extra voor een jarige straat (×3, ×5 bij een rond jubileum)
 */
public record PointsBreakdown(
    int basePoints,
    int fullStreetPoints,
    int discoveryPoints,
    int weatherPoints,
    int treasurePoints,
    int groupPoints,
    int goldenPoints,
    int birthdayPoints) {

  /** Geen punten. */
  public static final PointsBreakdown NONE = new PointsBreakdown(0, 0, 0, 0, 0, 0, 0, 0);

  /**
   * Leest een bewaarde opbouw. Velden die later bijkwamen (schatkist, groep, goud, jarig) ontbreken
   * in oudere JSON en worden dan 0.
   *
   * @param basePoints basispunten
   * @param fullStreetPoints extra voor een volledige straat
   * @param discoveryPoints extra voor een nieuwe straat
   * @param weatherPoints extra van de weerbonus
   * @param treasurePoints schatkist, of null
   * @param groupPoints groepsbonus, of null
   * @param goldenPoints gouden straat, of null
   * @param birthdayPoints jarige straat, of null
   * @return de opbouw
   */
  @JsonCreator
  static PointsBreakdown fromJson(
      @JsonProperty("basePoints") Integer basePoints,
      @JsonProperty("fullStreetPoints") Integer fullStreetPoints,
      @JsonProperty("discoveryPoints") Integer discoveryPoints,
      @JsonProperty("weatherPoints") Integer weatherPoints,
      @JsonProperty("treasurePoints") Integer treasurePoints,
      @JsonProperty("groupPoints") Integer groupPoints,
      @JsonProperty("goldenPoints") Integer goldenPoints,
      @JsonProperty("birthdayPoints") Integer birthdayPoints) {
    return new PointsBreakdown(
        orZero(basePoints),
        orZero(fullStreetPoints),
        orZero(discoveryPoints),
        orZero(weatherPoints),
        orZero(treasurePoints),
        orZero(groupPoints),
        orZero(goldenPoints),
        orZero(birthdayPoints));
  }

  private static int orZero(Integer value) {
    return value == null ? 0 : value;
  }

  /**
   * Opbouw zonder jarige straat.
   *
   * @param basePoints basispunten
   * @param fullStreetPoints extra voor een volledige straat
   * @param discoveryPoints extra voor een nieuwe straat
   * @param weatherPoints extra van de weerbonus
   * @param treasurePoints schatkist
   * @param groupPoints groepsbonus
   * @param goldenPoints gouden straat
   */
  public PointsBreakdown(
      int basePoints,
      int fullStreetPoints,
      int discoveryPoints,
      int weatherPoints,
      int treasurePoints,
      int groupPoints,
      int goldenPoints) {
    this(
        basePoints,
        fullStreetPoints,
        discoveryPoints,
        weatherPoints,
        treasurePoints,
        groupPoints,
        goldenPoints,
        0);
  }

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
        0,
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
    this(basePoints, fullStreetPoints, discoveryPoints, weatherPoints, 0, 0, 0, 0);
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
        goldenPoints,
        birthdayPoints);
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
        goldenPoints + points,
        birthdayPoints);
  }

  /**
   * Dezelfde opbouw met punten van een jarige straat erbij.
   *
   * @param points extra punten
   * @return nieuwe opbouw
   */
  public PointsBreakdown withBirthday(int points) {
    return new PointsBreakdown(
        basePoints,
        fullStreetPoints,
        discoveryPoints,
        weatherPoints,
        treasurePoints,
        groupPoints,
        goldenPoints,
        birthdayPoints + points);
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
        goldenPoints + other.goldenPoints,
        birthdayPoints + other.birthdayPoints);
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
        + goldenPoints
        + birthdayPoints;
  }
}
