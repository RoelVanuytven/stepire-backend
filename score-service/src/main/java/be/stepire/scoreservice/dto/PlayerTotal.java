package be.stepire.scoreservice.dto;

/**
 * Het totaal van één speler in een gebied, rechtstreeks uit een groepeer-query (rijk of punten).
 *
 * @param playerId de speler
 * @param total de som (meter of punten)
 */
public record PlayerTotal(String playerId, Long total) {}
