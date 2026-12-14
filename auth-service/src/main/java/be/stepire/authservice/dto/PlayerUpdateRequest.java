package be.stepire.authservice.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Wijziging van het eigen profiel. Beide velden zijn optioneel: wat ontbreekt, blijft zoals het
 * was.
 *
 * @param playerName nieuwe spelersnaam: 3 tot 20 letters, cijfers, _ of -
 * @param color nieuwe kleur op de kaart, als #RRGGBB
 */
public record PlayerUpdateRequest(
    @Size(min = 3, max = 20, message = "moet 3 tot 20 tekens lang zijn")
        @Pattern(
            regexp = "^[\\p{L}0-9_-]*$",
            message = "mag enkel letters, cijfers, _ en - bevatten")
        String playerName,
    @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "moet een kleur zijn zoals #C4552D")
        String color) {}
