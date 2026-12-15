package be.stepire.walkservice.dto;

/**
 * Hoe de punten van een wandeling opgebouwd zijn; de delen samen zijn het totaal.
 *
 * @param basePoints basispunten (1 punt per 10 m)
 * @param fullStreetPoints extra voor volledig gewandelde straten (+25%)
 * @param discoveryPoints extra voor straten die je voor het eerst wandelt (×2)
 * @param weatherPoints extra van de weerbonus (×1,5)
 * @param treasurePoints de schatkist (+50); null bij wandelingen van vóór 0.8.0
 * @param groupPoints extra van de groepsbonus; null bij wandelingen van vóór 0.9.0
 * @param goldenPoints extra voor een gouden straat; null bij wandelingen van vóór 0.12.0
 * @param birthdayPoints extra voor een jarige straat; null bij wandelingen van vóór 0.13.0
 */
public record PointsBreakdownResponse(
    int basePoints,
    int fullStreetPoints,
    int discoveryPoints,
    int weatherPoints,
    Integer treasurePoints,
    Integer groupPoints,
    Integer goldenPoints,
    Integer birthdayPoints) {}
