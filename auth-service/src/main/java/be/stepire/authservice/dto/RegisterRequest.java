package be.stepire.authservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Gegevens om een account aan te maken.
 *
 * @param playerName spelersnaam: 3 tot 20 letters, cijfers, _ of -
 * @param email e-mailadres om mee in te loggen
 * @param password wachtwoord van minstens 8 tekens
 * @param isThirteenOrOlder antwoord op "Ben je 13 jaar of ouder?"
 * @param parentEmail e-mailadres van een ouder; verplicht als de speler jonger is dan 13
 */
public record RegisterRequest(
    @NotBlank(message = "is verplicht")
        @Size(min = 3, max = 20, message = "moet 3 tot 20 tekens lang zijn")
        @Pattern(
            regexp = "^[\\p{L}0-9_-]*$",
            message = "mag enkel letters, cijfers, _ en - bevatten")
        String playerName,
    @NotBlank(message = "is verplicht")
        @Email(message = "is geen geldig e-mailadres")
        @Size(max = 254, message = "is te lang")
        String email,
    @NotBlank(message = "is verplicht")
        @Size(min = 8, max = 72, message = "moet 8 tot 72 tekens lang zijn")
        String password,
    @NotNull(message = "is verplicht") Boolean isThirteenOrOlder,
    @Email(message = "is geen geldig e-mailadres") @Size(max = 254, message = "is te lang")
        String parentEmail) {}
