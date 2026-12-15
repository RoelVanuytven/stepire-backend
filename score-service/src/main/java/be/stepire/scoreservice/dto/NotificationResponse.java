package be.stepire.scoreservice.dto;

import java.time.Instant;

/**
 * Eén melding voor de app.
 *
 * @param notificationId id
 * @param type soort (STREET_LOST, STREETS_DECAYED, SHIELD_EARNED, SHIELD_USED, TREASURE_FOUND)
 * @param text tekst om te tonen
 * @param streetId de straat, of null
 * @param streetName naam van de straat, of null
 * @param otherPlayerName de andere speler, of null
 * @param points punten erbij of eraf, of null
 * @param createdAt wanneer
 * @param read al gelezen
 */
public record NotificationResponse(
    long notificationId,
    String type,
    String text,
    String streetId,
    String streetName,
    String otherPlayerName,
    Integer points,
    Instant createdAt,
    boolean read) {}
