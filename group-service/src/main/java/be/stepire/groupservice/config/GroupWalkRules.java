package be.stepire.groupservice.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Regels voor groepswandelingen en de ranking van verenigingen ({@code stepire.group.walks}).
 *
 * @param scoreServiceUrl adres van de score-service (punten per maand en rijk)
 * @param presenceMeters samen = binnen zoveel meter van elkaar
 * @param presenceMinutes aanwezig = zoveel minuten samen
 * @param maxDuration een groepswandeling eindigt vanzelf na deze tijd
 * @param bonuses groepsbonus voor 2, 3 en 4+ aanwezigen
 * @param timeZone wat "deze maand" betekent
 */
@Validated
@ConfigurationProperties(prefix = "stepire.group.walks")
public record GroupWalkRules(
    @NotBlank String scoreServiceUrl,
    @Positive double presenceMeters,
    @Positive int presenceMinutes,
    @NotNull Duration maxDuration,
    @NotEmpty List<Double> bonuses,
    @NotBlank String timeZone) {

  /**
   * De groepsbonus voor een aantal aanwezigen (jij meegeteld).
   *
   * @param presentCount aantal aanwezigen
   * @return 1 voor één persoon, anders de bonus uit de regels (de laatste geldt voor meer)
   */
  public double bonusFor(int presentCount) {
    if (presentCount < 2) {
      return 1.0;
    }
    int index = Math.min(presentCount - 2, bonuses.size() - 1);
    return bonuses.get(index);
  }
}
