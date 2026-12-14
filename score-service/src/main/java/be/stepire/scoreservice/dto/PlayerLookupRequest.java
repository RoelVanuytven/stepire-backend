package be.stepire.scoreservice.dto;

import java.util.List;

/**
 * Vraag aan de auth-service: naam en kleur van deze spelers.
 *
 * @param playerIds de spelers
 */
public record PlayerLookupRequest(List<String> playerIds) {}
