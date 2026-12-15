package be.stepire.scoreservice.dto;

import java.util.List;

/**
 * Het resultaat van een wandeling.
 *
 * @param distanceMeters afstand die meetelt (na het wegfilteren)
 * @param points totaal aantal punten
 * @param streets de straten met punten, meeste punten eerst
 * @param breakdown hoe het totaal opgebouwd is (null bij wandelingen van vóór contract 0.7.0)
 */
public record ScoreWalkResponse(
    int distanceMeters,
    int points,
    List<StreetResultResponse> streets,
    PointsBreakdown breakdown) {}
