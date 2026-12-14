package be.stepire.scoreservice.dto;

import java.util.List;

/**
 * Het resultaat van een wandeling.
 *
 * @param distanceMeters afstand die meetelt (na het wegfilteren)
 * @param points totaal aantal punten
 * @param streets de straten met punten, meeste punten eerst
 */
public record ScoreWalkResponse(
    int distanceMeters, int points, List<StreetResultResponse> streets) {}
