package be.stepire.authservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Rijk en punten van een speler, zoals de score-service ze geeft.
 *
 * @param empireMeters lengte van alle straten van de speler
 * @param points totaal aantal punten
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PlayerTotals(long empireMeters, long points) {

  /** Geen straten en geen punten. */
  public static final PlayerTotals NONE = new PlayerTotals(0, 0);
}
