package be.stepire.walkservice.model;

/**
 * De opbouw van de punten, zoals bewaard bij de wandeling.
 *
 * @param basePoints basispunten
 * @param fullStreetPoints extra voor volledig gewandelde straten
 * @param discoveryPoints extra voor nieuwe straten
 * @param weatherPoints extra van de weerbonus
 * @param treasurePoints de schatkist; null bij wandelingen van vóór 0.8.0
 * @param groupPoints extra van de groepsbonus; null bij wandelingen van vóór 0.9.0
 * @param goldenPoints extra voor een gouden straat; null bij wandelingen van vóór 0.12.0
 * @param birthdayPoints extra voor een jarige straat; null bij wandelingen van vóór 0.13.0
 */
public record PointsBreakdownValue(
    int basePoints,
    int fullStreetPoints,
    int discoveryPoints,
    int weatherPoints,
    Integer treasurePoints,
    Integer groupPoints,
    Integer goldenPoints,
    Integer birthdayPoints) {}
