package be.stepire.mapservice.dto;

import java.util.List;

/**
 * Vraag aan de score-service: wie is de eigenaar van deze straten?
 *
 * @param streetIds de straten
 */
public record OwnersRequest(List<String> streetIds) {}
