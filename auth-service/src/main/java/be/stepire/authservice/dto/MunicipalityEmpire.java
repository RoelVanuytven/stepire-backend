package be.stepire.authservice.dto;

/**
 * Het rijk van een speler in één gemeente (uit de score-service).
 *
 * @param municipalityId sleutel van de gemeente
 * @param empireMeters lengte van zijn straten in die gemeente
 */
public record MunicipalityEmpire(String municipalityId, long empireMeters) {}
