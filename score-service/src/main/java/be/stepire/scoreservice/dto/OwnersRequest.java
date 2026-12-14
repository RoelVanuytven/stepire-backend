package be.stepire.scoreservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Vraag van de map-service: wie is de eigenaar van deze straten?
 *
 * @param streetIds de straten (hoogstens 2000)
 */
public record OwnersRequest(@NotNull @Size(max = 2000) List<String> streetIds) {}
