package be.stepire.scoreservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Eén lijn van een ranking, zoals de app ze krijgt.
 *
 * @param rank plaats in de volledige ranking (ook als er gezocht wordt)
 * @param playerName naam van de speler
 * @param color kleur van de speler
 * @param empireMeters rijk in het gebied, in meter
 * @param points punten in het gebied
 * @param title Eigenaar, Baron of Burgemeester voor de nummer 1 op rijk; anders null
 * @param isMe true als dit de speler is die de ranking opvraagt
 */
public record RankingEntryResponse(
    int rank,
    String playerName,
    String color,
    long empireMeters,
    long points,
    String title,
    @JsonProperty("isMe") boolean isMe) {}
