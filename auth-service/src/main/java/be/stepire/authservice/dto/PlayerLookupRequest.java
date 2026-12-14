package be.stepire.authservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Vraag van de score-service: naam en kleur van deze spelers.
 *
 * @param playerIds de spelers (hoogstens 2000)
 */
public record PlayerLookupRequest(@NotNull @Size(max = 2000) List<String> playerIds) {}
