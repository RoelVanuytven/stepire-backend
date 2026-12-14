package be.stepire.mapservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * De eigenaar van een straat, zoals de score-service hem geeft.
 *
 * @param streetId de straat
 * @param playerName naam van de eigenaar (null als de auth-service niet antwoordde)
 * @param color kleur van de eigenaar als #RRGGBB, of null
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OwnerInfo(String streetId, String playerName, String color) {}
