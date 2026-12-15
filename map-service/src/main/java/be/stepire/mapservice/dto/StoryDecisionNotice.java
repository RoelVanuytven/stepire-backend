package be.stepire.mapservice.dto;

/**
 * Melding aan de score-service: een voorstel is goed- of afgekeurd.
 *
 * @param streetId de straat
 * @param streetName naam van de straat
 * @param approved goedgekeurd of niet
 */
public record StoryDecisionNotice(String streetId, String streetName, boolean approved) {}
