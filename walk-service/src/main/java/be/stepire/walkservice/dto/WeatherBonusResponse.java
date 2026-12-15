package be.stepire.walkservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Het deel van het antwoord van de weather-service dat de walk-service nodig heeft.
 *
 * @param bonus NONE, RAIN of FROST
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WeatherBonusResponse(String bonus) {}
