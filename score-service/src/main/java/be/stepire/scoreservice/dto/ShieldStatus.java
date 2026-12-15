package be.stepire.scoreservice.dto;

/**
 * Schild en actieve dagen van een speler (voor het profiel).
 *
 * @param active de speler heeft nu een schild
 * @param activeStreakDays actieve dagen op rij tot gisteren
 * @param daysToShield nog zoveel actieve dagen tot een schild (0 met een schild)
 */
public record ShieldStatus(boolean active, int activeStreakDays, int daysToShield) {}
