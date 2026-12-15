package be.stepire.mapservice.dto;

/**
 * Wat een straat waard is voor de lusplanner.
 *
 * @param name straatnaam
 * @param lengthMeters lengte in meter
 * @param isNew je haalde er nog nooit punten (x2)
 * @param isMine de straat is al van jou
 */
public record StreetValue(String name, int lengthMeters, boolean isNew, boolean isMine) {}
