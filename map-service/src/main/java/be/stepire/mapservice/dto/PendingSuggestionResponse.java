package be.stepire.mapservice.dto;

import java.time.Instant;

/**
 * Een voorstel dat op een beheerder wacht (intern, voor het script op de server).
 *
 * @param suggestionId sleutel
 * @param streetId de straat
 * @param streetName naam van de straat
 * @param playerId wie het voorstel deed
 * @param namedAfter naar wie of wat de straat genoemd is
 * @param wikidataId Wikidata-id, of null
 * @param note uitleg, of null
 * @param createdAt wanneer
 */
public record PendingSuggestionResponse(
    long suggestionId,
    String streetId,
    String streetName,
    String playerId,
    String namedAfter,
    String wikidataId,
    String note,
    Instant createdAt) {}
