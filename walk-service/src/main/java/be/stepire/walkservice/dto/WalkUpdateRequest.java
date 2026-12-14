package be.stepire.walkservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Naam en notitie van een wandeling aanpassen.
 *
 * @param name nieuwe naam (1 tot 60 tekens)
 * @param note nieuwe notitie (hoogstens 500 tekens), of null
 */
public record WalkUpdateRequest(
    @NotBlank @Size(max = 60) String name, @Size(max = 500) String note) {}
