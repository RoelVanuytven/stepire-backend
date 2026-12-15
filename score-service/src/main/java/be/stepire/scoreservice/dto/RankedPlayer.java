package be.stepire.scoreservice.dto;

/**
 * Een speler in een ranking, nog zonder naam.
 *
 * @param playerId de speler
 * @param empireMeters zijn rijk in het gebied
 * @param points zijn punten in het gebied
 */
public record RankedPlayer(String playerId, long empireMeters, long points) {}
