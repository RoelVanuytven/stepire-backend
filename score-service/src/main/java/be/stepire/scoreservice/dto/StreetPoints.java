package be.stepire.scoreservice.dto;

/**
 * De punten voor één straat in één wandeling.
 *
 * @param points de punten
 * @param countedMeters meters die meetelden (gaan af van het budget van vandaag)
 */
public record StreetPoints(int points, int countedMeters) {}
