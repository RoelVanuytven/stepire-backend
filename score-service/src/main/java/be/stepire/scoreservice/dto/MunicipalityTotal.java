package be.stepire.scoreservice.dto;

/**
 * Het rijk van een speler in één gemeente.
 *
 * @param municipalityId sleutel van de gemeente
 * @param empireMeters lengte van de straten in die gemeente die van de speler zijn
 */
public record MunicipalityTotal(String municipalityId, Long empireMeters) {}
