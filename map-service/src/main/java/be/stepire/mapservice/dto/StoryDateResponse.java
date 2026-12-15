package be.stepire.mapservice.dto;

import be.stepire.mapservice.model.StoryDateKind;

/**
 * Een dag uit een straatverhaal, met een tekst voor de app.
 *
 * @param kind soort datum
 * @param month maand (1-12)
 * @param day dag (1-31)
 * @param year jaar, of null bij een feestdag
 * @param label bv. "geboren op 19 maart 1826"
 */
public record StoryDateResponse(
    StoryDateKind kind, int month, int day, Integer year, String label) {}
