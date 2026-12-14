package be.stepire.mapservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * Een lid van een relatie in een antwoord van Overpass, bv. één stuk van een gemeentegrens.
 *
 * @param type soort lid: way, node of relation
 * @param role rol in de relatie (outer, inner, ...)
 * @param geometry de punten van het lid (enkel bij een way)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OverpassMember(String type, String role, List<OverpassPoint> geometry) {}
