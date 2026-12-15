package be.stepire.scoreservice.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.time.ZoneId;

/**
 * De spelregels, uit {@code stepire.score.rules} in {@code application.yml}.
 *
 * @param metersPerPoint zoveel meter wandelen = 1 punt
 * @param fullStreetRatio vanaf dit deel van de straat telt ze als volledig bewandeld
 * @param fullStreetBonus vermenigvuldiging voor een volledig bewandelde straat
 * @param firstTimeMultiplier vermenigvuldiging de eerste keer in een straat
 * @param dailyPasses per dag hoogstens zoveel keer de lengte van een straat
 * @param maxAccuracyMeters GPS-punten met een slechtere nauwkeurigheid tellen niet
 * @param maxSpeedKmh stukken die sneller gaan tellen niet
 * @param maxJumpMeters een sprong tussen twee punten die groter is, telt niet
 * @param matchDistanceMeters hoe ver een punt van een straat mag liggen om erbij te horen
 * @param sampleMeters om de zoveel meter langs het spoor de straat zoeken
 * @param bucketMeters lengte van een stukje straat voor "volledig bewandeld"
 * @param timeZone tijdzone voor "per dag"
 * @param weatherMultiplier vermenigvuldiging bij een weerbonus (regen of vrieskou)
 */
public record ScoreRules(
    @Positive int metersPerPoint,
    @Positive double fullStreetRatio,
    @Positive double fullStreetBonus,
    @Positive double firstTimeMultiplier,
    @Positive int dailyPasses,
    @Positive double maxAccuracyMeters,
    @Positive double maxSpeedKmh,
    @Positive double maxJumpMeters,
    @Positive double matchDistanceMeters,
    @Positive double sampleMeters,
    @Positive double bucketMeters,
    @NotBlank String timeZone,
    @Positive double weatherMultiplier) {

  /**
   * De regels zoals in de opzet van het spel. Handig voor tests.
   *
   * @return de standaardregels
   */
  public static ScoreRules defaults() {
    return new ScoreRules(10, 0.9, 1.25, 2, 2, 25, 12, 100, 20, 5, 10, "Europe/Brussels", 1.5);
  }

  /**
   * De tijdzone als {@link ZoneId}.
   *
   * @return de tijdzone
   */
  public ZoneId zone() {
    return ZoneId.of(timeZone);
  }

  /**
   * De vermenigvuldiging voor de weerbonus van een wandeling.
   *
   * @param weatherBonus NONE, RAIN of FROST (van de walk-service); null = NONE
   * @return {@link #weatherMultiplier()} bij RAIN of FROST, anders 1
   */
  public double multiplierFor(String weatherBonus) {
    return "RAIN".equals(weatherBonus) || "FROST".equals(weatherBonus) ? weatherMultiplier : 1.0;
  }
}
