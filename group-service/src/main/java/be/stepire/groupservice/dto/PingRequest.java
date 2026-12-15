package be.stepire.groupservice.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * De plaats van een deelnemer tijdens een groepswandeling.
 *
 * @param lat breedtegraad
 * @param lon lengtegraad
 */
public record PingRequest(
    @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
    @NotNull @DecimalMin("-180") @DecimalMax("180") Double lon) {}
