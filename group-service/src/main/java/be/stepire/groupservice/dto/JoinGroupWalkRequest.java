package be.stepire.groupservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * "Ik wandel mee": de code van de groepswandeling.
 *
 * @param code 6 tekens (hoofdletters maken niet uit)
 */
public record JoinGroupWalkRequest(@NotBlank @Size(min = 6, max = 6) String code) {}
