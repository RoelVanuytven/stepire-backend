package be.stepire.scoreservice.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * De map-service meldt dat een voorstel voor een straatverhaal goed- of afgekeurd is.
 *
 * @param streetId de straat
 * @param streetName naam van de straat, of null
 * @param approved goedgekeurd of niet
 */
public record StoryDecisionRequest(
    @NotBlank String streetId, String streetName, boolean approved) {}
