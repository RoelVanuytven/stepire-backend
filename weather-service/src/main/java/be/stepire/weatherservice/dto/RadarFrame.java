package be.stepire.weatherservice.dto;

import java.time.Instant;

/**
 * Eén radarbeeld van LibreWXR.
 *
 * @param time tijdstip van het beeld
 * @param path pad van de tegels van dit beeld, bv. {@code /v2/radar/1797313800}
 */
public record RadarFrame(Instant time, String path) {}
