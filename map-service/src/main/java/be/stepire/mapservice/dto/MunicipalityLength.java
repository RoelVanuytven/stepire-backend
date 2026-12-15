package be.stepire.mapservice.dto;

/**
 * De totale lengte van de straten van één gemeente.
 *
 * @param municipalityId sleutel van de gemeente
 * @param totalLengthMeters som van de lengtes van al haar straten
 */
public record MunicipalityLength(String municipalityId, Long totalLengthMeters) {}
