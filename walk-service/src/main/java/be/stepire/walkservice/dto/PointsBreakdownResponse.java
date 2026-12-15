package be.stepire.walkservice.dto;

/**
 * Hoe de punten van een wandeling opgebouwd zijn; de vier delen samen zijn het totaal.
 *
 * @param basePoints basispunten (1 punt per 10 m)
 * @param fullStreetPoints extra voor volledig gewandelde straten (+25%)
 * @param discoveryPoints extra voor straten die je voor het eerst wandelt (×2)
 * @param weatherPoints extra van de weerbonus (×1,5)
 */
public record PointsBreakdownResponse(
    int basePoints, int fullStreetPoints, int discoveryPoints, int weatherPoints) {}
