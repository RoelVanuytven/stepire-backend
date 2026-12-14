package be.stepire.mapservice.dto;

/**
 * Een punt in een antwoord van Overpass.
 *
 * @param lat breedtegraad
 * @param lon lengtegraad
 */
public record OverpassPoint(double lat, double lon) {}
