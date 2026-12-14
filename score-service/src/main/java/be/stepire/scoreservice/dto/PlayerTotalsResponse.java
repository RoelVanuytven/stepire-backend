package be.stepire.scoreservice.dto;

/**
 * Rijk en punten van een speler.
 *
 * @param empireMeters lengte van alle straten van de speler
 * @param points totaal aantal punten
 */
public record PlayerTotalsResponse(long empireMeters, long points) {}
