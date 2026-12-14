package be.stepire.mapservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * Het antwoord van een Overpass-server.
 *
 * @param elements de gevonden wegen en grenzen
 * @param remark foutmelding van Overpass bij een afgebroken zoekopdracht (bv. te lang bezig)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OverpassResponse(List<OverpassElement> elements, String remark) {}
