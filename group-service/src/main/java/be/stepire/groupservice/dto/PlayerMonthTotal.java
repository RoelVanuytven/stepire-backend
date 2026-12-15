package be.stepire.groupservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Punten van één speler in een maand en zijn rijk (van de score-service).
 *
 * @param playerId de speler
 * @param monthPoints punten in de maand
 * @param empireMeters lengte van zijn straten
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PlayerMonthTotal(String playerId, long monthPoints, long empireMeters) {}
