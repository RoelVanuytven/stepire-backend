package be.stepire.groupservice.dto;

import java.util.List;

/**
 * Vraag aan de score-service: punten in een maand en rijk van een lijst spelers.
 *
 * @param playerIds de spelers
 * @param month de maand, als {@code 2026-12}
 */
public record MonthTotalsRequest(List<String> playerIds, String month) {}
