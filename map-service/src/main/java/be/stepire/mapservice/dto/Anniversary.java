package be.stepire.mapservice.dto;

import be.stepire.mapservice.model.StoryDateKind;

/**
 * Een dag waarop een straat jarig is, zonder tekst (voor de kaart en de score-service).
 *
 * @param kind soort datum
 * @param month maand (1-12)
 * @param day dag (1-31)
 * @param year jaar, of null bij een feestdag
 */
public record Anniversary(StoryDateKind kind, int month, int day, Integer year) {}
