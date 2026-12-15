package be.stepire.scoreservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Vraag van de group-service: punten deze maand en rijk van een lijst spelers.
 *
 * @param playerIds de spelers (hoogstens 5000)
 * @param month de maand, als {@code 2026-12}
 */
public record MonthTotalsRequest(
    @NotNull @Size(max = 5000) List<String> playerIds,
    @NotNull @Pattern(regexp = "\\d{4}-\\d{2}") String month) {}
