package be.stepire.authservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * Rijk en punten van een speler, zoals de score-service ze geeft.
 *
 * @param empireMeters lengte van alle straten van de speler
 * @param points totaal aantal punten
 * @param municipalities rijk per gemeente, grootste eerst (kan null zijn bij een oudere
 *     score-service)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PlayerTotals(
    long empireMeters, long points, List<MunicipalityEmpire> municipalities) {

  /** Geen straten en geen punten. */
  public static final PlayerTotals NONE = new PlayerTotals(0, 0, List.of());
}
