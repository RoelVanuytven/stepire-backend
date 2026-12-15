package be.stepire.scoreservice.dto;

/**
 * Eén badge voor het profiel.
 *
 * @param badgeId vaste sleutel (bv. ONTDEKKER)
 * @param name naam
 * @param description wat je ervoor moet doen
 * @param earned behaald
 * @param progress hoever je staat (hoogstens {@code target})
 * @param target doel
 */
public record BadgeResponse(
    String badgeId, String name, String description, boolean earned, int progress, int target) {}
