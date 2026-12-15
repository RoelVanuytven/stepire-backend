package be.stepire.walkservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Aanwezigheid bij een groepswandeling, zoals de group-service ze geeft.
 *
 * @param presentCount aantal aanwezigen (de speler meegeteld)
 * @param multiplier de groepsbonus (1 zonder bonus)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PresenceResponse(int presentCount, double multiplier) {

  /** Geen groepsbonus. */
  public static final PresenceResponse ALONE = new PresenceResponse(1, 1.0);
}
