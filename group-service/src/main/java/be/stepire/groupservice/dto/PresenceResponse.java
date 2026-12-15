package be.stepire.groupservice.dto;

/**
 * Aanwezigheid van een speler bij een groepswandeling (voor de walk-service).
 *
 * @param presentCount aantal aanwezigen samen met de speler (hij meegeteld); 1 = alleen
 * @param multiplier de groepsbonus (1 zonder bonus)
 */
public record PresenceResponse(int presentCount, double multiplier) {}
