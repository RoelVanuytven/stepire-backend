package be.stepire.authservice.dto;

/**
 * Wat andere spelers van iemand mogen zien: naam en kleur.
 *
 * @param playerId de speler
 * @param playerName zijn naam
 * @param color zijn kleur als #RRGGBB
 */
public record PlayerSummaryResponse(String playerId, String playerName, String color) {}
