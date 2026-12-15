package be.stepire.authservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Een spelersnaam melden.
 *
 * @param playerName de naam zoals in de app getoond
 * @param reason waarom (optioneel)
 */
public record ReportRequest(
    @NotBlank @Size(max = 40) String playerName, @Size(max = 200) String reason) {}
