package be.stepire.weatherservice.dto;

/**
 * Wat een radar zegt over regen.
 *
 * @param raining true als het regende
 * @param source de radar, bv. "LibreWXR" of "EUMETNET OPERA"
 */
public record RainReading(boolean raining, String source) {}
