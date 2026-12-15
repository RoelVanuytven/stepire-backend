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
 * @param shield schild en actieve dagen (null bij een oudere score-service)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PlayerTotals(
    long empireMeters, long points, List<MunicipalityEmpire> municipalities, ShieldStatus shield) {

  /** Geen straten en geen punten. */
  public static final PlayerTotals NONE = new PlayerTotals(0, 0, List.of(), null);

  /**
   * Totalen zonder schild.
   *
   * @param empireMeters lengte van alle straten
   * @param points punten
   * @param municipalities rijk per gemeente
   */
  public PlayerTotals(long empireMeters, long points, List<MunicipalityEmpire> municipalities) {
    this(empireMeters, points, municipalities, null);
  }
}
