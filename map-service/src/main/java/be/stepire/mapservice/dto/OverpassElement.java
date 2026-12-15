package be.stepire.mapservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;

/**
 * Eén element in een antwoord van Overpass: een weg (way) of een grens (relation).
 *
 * @param type way of relation
 * @param id id in OpenStreetMap
 * @param tags de eigenschappen, bv. name en highway
 * @param geometry de punten van een weg
 * @param members de leden van een relatie
 * @param bounds kader rond het element (enkel bij {@code out bb}, voor de lijst van gemeenten)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OverpassElement(
    String type,
    long id,
    Map<String, String> tags,
    List<OverpassPoint> geometry,
    List<OverpassMember> members,
    OverpassBounds bounds) {

  /**
   * Element zonder kader (zoals bij {@code out geom}).
   *
   * @param type way of relation
   * @param id id in OpenStreetMap
   * @param tags de eigenschappen
   * @param geometry de punten van een weg
   * @param members de leden van een relatie
   */
  public OverpassElement(
      String type,
      long id,
      Map<String, String> tags,
      List<OverpassPoint> geometry,
      List<OverpassMember> members) {
    this(type, id, tags, geometry, members, null);
  }

  /**
   * Leest een eigenschap.
   *
   * @param key naam van de eigenschap
   * @return de waarde, of null als ze ontbreekt
   */
  public String tag(String key) {
    return tags == null ? null : tags.get(key);
  }
}
