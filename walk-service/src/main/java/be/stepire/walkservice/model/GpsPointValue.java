package be.stepire.walkservice.model;

import java.time.Instant;

/**
 * Eén GPS-punt zoals de gsm het doorgaf. Deel van een {@link Walk}-document.
 *
 * @param lat breedtegraad
 * @param lon lengtegraad
 * @param time tijdstip van de meting (UTC)
 * @param accuracyMeters nauwkeurigheid volgens de gsm, in meter
 */
public record GpsPointValue(double lat, double lon, Instant time, double accuracyMeters) {}
