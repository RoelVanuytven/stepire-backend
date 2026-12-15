package be.stepire.walkservice.model;

/**
 * De opbouw van de punten, zoals bewaard bij de wandeling.
 *
 * @param basePoints basispunten
 * @param fullStreetPoints extra voor volledig gewandelde straten
 * @param discoveryPoints extra voor nieuwe straten
 * @param weatherPoints extra van de weerbonus
 */
public record PointsBreakdownValue(
    int basePoints, int fullStreetPoints, int discoveryPoints, int weatherPoints) {}
