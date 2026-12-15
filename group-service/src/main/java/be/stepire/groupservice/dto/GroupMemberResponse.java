package be.stepire.groupservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Een lid van een groep, zoals de app het krijgt.
 *
 * @param playerName naam van de speler
 * @param color kleur van de speler
 * @param isOwner true voor de eigenaar van de groep
 */
public record GroupMemberResponse(
    String playerName, String color, @JsonProperty("isOwner") boolean isOwner) {}
