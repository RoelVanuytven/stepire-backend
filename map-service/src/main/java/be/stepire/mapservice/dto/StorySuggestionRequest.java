package be.stepire.mapservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Een voorstel van een speler voor het verhaal van een straat.
 *
 * @param namedAfter naar wie of wat de straat genoemd is
 * @param wikidataId Wikidata-id (bv. Q2183476), mag leeg zijn
 * @param note uitleg, mag leeg zijn
 */
public record StorySuggestionRequest(
    @NotBlank @Size(min = 3, max = 120) String namedAfter,
    @Pattern(regexp = "^Q[1-9][0-9]{0,10}$", message = "moet een Wikidata-id zijn, bv. Q2183476")
        String wikidataId,
    @Size(max = 500) String note) {}
