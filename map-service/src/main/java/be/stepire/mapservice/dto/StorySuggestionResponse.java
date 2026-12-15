package be.stepire.mapservice.dto;

import be.stepire.mapservice.model.SuggestionStatus;
import java.time.Instant;

/**
 * Een bewaard voorstel.
 *
 * @param suggestionId sleutel
 * @param streetId de straat
 * @param status stand
 * @param createdAt wanneer
 */
public record StorySuggestionResponse(
    long suggestionId, String streetId, SuggestionStatus status, Instant createdAt) {}
