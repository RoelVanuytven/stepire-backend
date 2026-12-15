package be.stepire.groupservice.dto;

/**
 * Een deelnemer van een groepswandeling.
 *
 * @param playerName spelersnaam
 * @param color kleur van de speler
 * @param present al 15 minuten samen gewandeld met iemand anders
 */
public record GroupWalkParticipantResponse(String playerName, String color, boolean present) {}
