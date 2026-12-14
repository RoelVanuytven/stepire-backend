package be.stepire.scoreservice.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * Eén GPS-punt zoals de gsm het doorgaf.
 *
 * @param lat breedtegraad
 * @param lon lengtegraad
 * @param time tijdstip van de meting
 * @param accuracyMeters nauwkeurigheid in meter
 */
public record GpsPoint(double lat, double lon, @NotNull Instant time, double accuracyMeters) {}
