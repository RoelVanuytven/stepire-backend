package be.stepire.scoreservice.dto;

/**
 * Punten van één speler in één maand en zijn rijk van nu.
 *
 * @param playerId de speler
 * @param monthPoints punten in de maand
 * @param empireMeters lengte van zijn straten
 */
public record PlayerMonthTotal(String playerId, long monthPoints, long empireMeters) {}
