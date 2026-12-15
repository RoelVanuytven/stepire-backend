package be.stepire.scoreservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * Een straat zoals de map-service ze geeft.
 *
 * @param streetId sleutel
 * @param name straatnaam
 * @param districtId deelgemeente (voor de rankings)
 * @param municipalityId gemeente (voor de rankings)
 * @param lengthMeters lengte in meter
 * @param lines de lijnen; elke lijn is een lijst [lon, lat]
 * @param provinceId provincie (voor de rankings, sinds 0.12.0)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MapStreet(
    String streetId,
    String name,
    String districtId,
    String municipalityId,
    int lengthMeters,
    List<List<List<Double>>> lines,
    String provinceId) {

  /**
   * Een straat zonder provincie (oudere map-service, tests).
   *
   * @param streetId sleutel
   * @param name naam
   * @param districtId deelgemeente
   * @param municipalityId gemeente
   * @param lengthMeters lengte
   * @param lines lijnen
   */
  public MapStreet(
      String streetId,
      String name,
      String districtId,
      String municipalityId,
      int lengthMeters,
      List<List<List<Double>>> lines) {
    this(streetId, name, districtId, municipalityId, lengthMeters, lines, null);
  }
}
