package be.stepire.walkservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * Het resultaat van de score-service.
 *
 * @param distanceMeters afstand die meetelt
 * @param points totaal aantal punten
 * @param streets de straten met punten
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScoreWalkResponse(int distanceMeters, int points, List<WalkStreetResponse> streets) {}
