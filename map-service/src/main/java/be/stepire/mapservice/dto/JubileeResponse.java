package be.stepire.mapservice.dto;

import be.stepire.mapservice.model.StoryDateKind;

/**
 * Een straat met een rond jubileum op een dag (intern, voor de melding vooraf).
 *
 * @param streetId de straat
 * @param streetName naam van de straat
 * @param municipalityId gemeente
 * @param title naar wie of wat de straat genoemd is
 * @param kind soort datum
 * @param years hoeveel jaar
 * @param multiplier 5
 */
public record JubileeResponse(
    String streetId,
    String streetName,
    String municipalityId,
    String title,
    StoryDateKind kind,
    Integer years,
    int multiplier) {}
