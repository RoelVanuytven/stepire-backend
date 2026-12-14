package be.stepire.scoreservice.dto;

/**
 * Wat één wandeling in één straat deed, voor de punten berekend worden.
 *
 * @param street de straat
 * @param walkedMeters gewandelde meters in deze straat
 * @param coverage deel van de straat dat bewandeld is (0 tot 1)
 */
public record StreetWalk(MapStreet street, double walkedMeters, double coverage) {}
