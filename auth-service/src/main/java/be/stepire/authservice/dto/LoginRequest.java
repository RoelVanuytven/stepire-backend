package be.stepire.authservice.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Gegevens om in te loggen.
 *
 * @param email e-mailadres van het account
 * @param password wachtwoord
 */
public record LoginRequest(
    @NotBlank(message = "is verplicht") String email,
    @NotBlank(message = "is verplicht") String password) {}
