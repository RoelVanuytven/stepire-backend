package be.stepire.mapservice.dto;

/**
 * Eén punt op de kaart.
 *
 * @param lon lengtegraad (oost-west)
 * @param lat breedtegraad (noord-zuid)
 */
public record GeoPoint(double lon, double lat) {}
