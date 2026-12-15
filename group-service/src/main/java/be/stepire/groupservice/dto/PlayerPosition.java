package be.stepire.groupservice.dto;

import java.time.Instant;

/**
 * Waar een deelnemer was in één minuut (invoer voor de aanwezigheid).
 *
 * @param playerId de speler
 * @param minute begin van de minuut
 * @param lat breedtegraad
 * @param lon lengtegraad
 */
public record PlayerPosition(String playerId, Instant minute, double lat, double lon) {}
