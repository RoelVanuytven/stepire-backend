package be.stepire.weatherservice.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * Vraag van de walk-service: welke weerbonus hoort bij deze wandeling?
 *
 * @param lat breedtegraad van het midden van de wandeling
 * @param lon lengtegraad van het midden van de wandeling
 * @param startedAt begin van de wandeling
 * @param endedAt einde van de wandeling
 */
public record WalkWeatherRequest(
    @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
    @NotNull @DecimalMin("-180") @DecimalMax("180") Double lon,
    @NotNull Instant startedAt,
    @NotNull Instant endedAt) {}
