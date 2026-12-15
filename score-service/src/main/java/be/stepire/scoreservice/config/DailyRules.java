package be.stepire.scoreservice.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Regels per dag: actieve dagen, de 1%-regel, het schild en de schatkist ({@code
 * stepire.score.daily} in application.yml).
 *
 * @param activeDayMeters vanaf zoveel meter in de straten is een dag actief
 * @param decayPercent zoveel procent punten per straat verlies je na een inactieve dag
 * @param shieldAfterDays na zoveel actieve dagen op rij krijg je een schild
 * @param treasurePoints punten voor de schatkist
 * @param treasureRadiusMeters de schatkist ligt hoogstens zo ver van je plaats
 * @param nightlyCron wanneer de nachtelijke taak loopt (tijdzone van de spelregels)
 * @param goldenEvery gemiddeld 1 op zoveel straten is elke dag goud (x3); 0 = uit
 */
@Validated
@ConfigurationProperties(prefix = "stepire.score.daily")
public record DailyRules(
    @Positive int activeDayMeters,
    @Positive int decayPercent,
    @Positive int shieldAfterDays,
    @Min(0) int treasurePoints,
    @Positive int treasureRadiusMeters,
    @NotBlank String nightlyCron,
    @Min(0) int goldenEvery) {

  /**
   * De standaardregels (ook voor tests).
   *
   * @return 500 m, 1%, 7 dagen, +50, 1 km, 03:05, 1 op 150 straten goud
   */
  public static DailyRules defaults() {
    return new DailyRules(500, 1, 7, 50, 1000, "0 5 3 * * *", 150);
  }
}
