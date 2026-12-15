package be.stepire.walkservice.dto;

import java.time.Instant;

/**
 * Wat de walk-service naar de weather-service stuurt om de weerbonus te kennen.
 *
 * @param lat breedtegraad van het midden van de wandeling
 * @param lon lengtegraad van het midden van de wandeling
 * @param startedAt begin van de wandeling
 * @param endedAt einde van de wandeling
 */
public record WalkWeatherRequest(double lat, double lon, Instant startedAt, Instant endedAt) {}
