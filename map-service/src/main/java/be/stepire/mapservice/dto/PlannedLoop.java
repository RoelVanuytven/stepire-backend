package be.stepire.mapservice.dto;

import java.util.List;

/**
 * Een berekende lus, vóór ze een antwoord wordt.
 *
 * @param lengthMeters lengte
 * @param expectedPoints verwachte punten
 * @param newStreets nieuwe straten
 * @param conquerableStreets straten die nog niet van jou zijn
 * @param streetNames straten in volgorde
 * @param line de punten van de lus
 * @param instructions de instructies voor de gesproken route
 */
public record PlannedLoop(
    int lengthMeters,
    int expectedPoints,
    int newStreets,
    int conquerableStreets,
    List<String> streetNames,
    List<GeoPoint> line,
    List<LoopInstruction> instructions) {

  /**
   * Een lus zonder instructies (zoals vóór contract 0.16.0, bv. in tests).
   *
   * @param lengthMeters lengte
   * @param expectedPoints verwachte punten
   * @param newStreets nieuwe straten
   * @param conquerableStreets straten die nog niet van jou zijn
   * @param streetNames straten in volgorde
   * @param line de punten van de lus
   */
  public PlannedLoop(
      int lengthMeters,
      int expectedPoints,
      int newStreets,
      int conquerableStreets,
      List<String> streetNames,
      List<GeoPoint> line) {
    this(
        lengthMeters, expectedPoints, newStreets, conquerableStreets, streetNames, line, List.of());
  }
}
