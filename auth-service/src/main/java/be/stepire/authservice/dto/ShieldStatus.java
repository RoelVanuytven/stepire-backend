package be.stepire.authservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Schild en actieve dagen van een speler, zoals de score-service ze geeft.
 *
 * @param active de speler heeft nu een schild
 * @param activeStreakDays actieve dagen op rij tot gisteren
 * @param daysToShield nog zoveel actieve dagen tot een schild (0 met een schild)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ShieldStatus(boolean active, int activeStreakDays, int daysToShield) {}
