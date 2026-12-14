package be.stepire.scoreservice.dto;

/**
 * Een stuk van het spoor tussen twee GPS-punten dat meetelt.
 *
 * @param from beginpunt
 * @param to eindpunt
 * @param lengthMeters lengte in meter
 */
public record TrackSegment(GpsPoint from, GpsPoint to, double lengthMeters) {}
