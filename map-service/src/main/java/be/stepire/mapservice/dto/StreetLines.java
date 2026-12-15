package be.stepire.mapservice.dto;

import java.util.List;

/**
 * Een straat met haar lijnen, als bouwsteen van het stratennet (lusplanner).
 *
 * @param streetId publieke sleutel
 * @param name straatnaam
 * @param lengthMeters lengte in meter
 * @param lines lijnen van {@link GeoPoint}s
 */
public record StreetLines(
    String streetId, String name, int lengthMeters, List<List<GeoPoint>> lines) {}
