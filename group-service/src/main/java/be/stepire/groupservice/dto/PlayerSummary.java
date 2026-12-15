package be.stepire.groupservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Naam en kleur van een speler, zoals de auth-service ze geeft.
 *
 * @param playerId de speler
 * @param playerName zijn naam
 * @param color zijn kleur
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PlayerSummary(String playerId, String playerName, String color) {}
