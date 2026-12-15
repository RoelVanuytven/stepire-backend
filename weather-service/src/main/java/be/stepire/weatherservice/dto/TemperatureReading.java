package be.stepire.weatherservice.dto;

/**
 * Een temperatuur met haar bron.
 *
 * @param celsius temperatuur in °C
 * @param source de bron, bv. "MET Norway" of "OpenWeatherMap"
 */
public record TemperatureReading(double celsius, String source) {}
