package be.stepire.mapservice.config;

import jakarta.validation.constraints.NotBlank;

/**
 * Eén gemeente van het speelgebied, zoals ze in {@code application.yml} staat.
 *
 * @param id eigen sleutel in kleine letters (bv. balen)
 * @param name naam van de gemeente
 * @param nisCode officiële code van de gemeente; in OpenStreetMap de tag {@code ref:INS}
 * @param province provincie
 */
public record MunicipalitySeed(
    @NotBlank String id, @NotBlank String name, @NotBlank String nisCode, String province) {}
