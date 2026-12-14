package be.stepire.walkservice.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.Instant;

/**
 * Eén GPS-punt in een verzoek.
 *
 * @param lat breedtegraad (-90 tot 90)
 * @param lon lengtegraad (-180 tot 180)
 * @param time tijdstip van de meting
 * @param accuracyMeters nauwkeurigheid in meter (0 of meer)
 */
public record GpsPointRequest(
    @DecimalMin("-90") @DecimalMax("90") double lat,
    @DecimalMin("-180") @DecimalMax("180") double lon,
    @NotNull Instant time,
    @PositiveOrZero double accuracyMeters) {}
