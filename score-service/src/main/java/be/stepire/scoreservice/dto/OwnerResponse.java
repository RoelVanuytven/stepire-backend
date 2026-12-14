package be.stepire.scoreservice.dto;

/**
 * De eigenaar van een straat.
 *
 * @param streetId de straat
 * @param playerId de eigenaar
 * @param playerName zijn naam, of null als de auth-service niet antwoordde
 * @param color zijn kleur als #RRGGBB, of null
 * @param points zijn punten in de straat
 */
public record OwnerResponse(
    String streetId, String playerId, String playerName, String color, int points) {}
