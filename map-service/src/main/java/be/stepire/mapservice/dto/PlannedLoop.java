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
 */
public record PlannedLoop(
    int lengthMeters,
    int expectedPoints,
    int newStreets,
    int conquerableStreets,
    List<String> streetNames,
    List<GeoPoint> line) {}
