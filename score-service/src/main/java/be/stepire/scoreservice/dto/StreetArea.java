package be.stepire.scoreservice.dto;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Een straat met de gebieden waarin ze ligt: alles wat nodig is om de eigenaar en de rankings bij
 * te werken.
 *
 * @param streetId de straat
 * @param districtId haar deelgemeente (null bij punten van voor fase 5)
 * @param municipalityId haar gemeente (null bij punten van voor fase 5)
 * @param lengthMeters haar lengte; telt mee in het rijk van de eigenaar
 */
public record StreetArea(
    String streetId, String districtId, String municipalityId, int lengthMeters) {

  /**
   * Maakt de straat uit wat de map-service gaf.
   *
   * @param street de straat van de map-service
   * @return de straat met haar gebieden
   */
  public static StreetArea of(MapStreet street) {
    return new StreetArea(
        street.streetId(), street.districtId(), street.municipalityId(), street.lengthMeters());
  }

  /**
   * De drie rankings waarin deze straat meetelt. Een onbekend gebied valt weg.
   *
   * @return straat, deelgemeente en gemeente
   */
  public Set<RankingArea> rankingAreas() {
    Set<RankingArea> areas = new LinkedHashSet<>();
    areas.add(new RankingArea(RankingLevel.STREET, streetId));
    if (districtId != null) {
      areas.add(new RankingArea(RankingLevel.DISTRICT, districtId));
    }
    if (municipalityId != null) {
      areas.add(new RankingArea(RankingLevel.MUNICIPALITY, municipalityId));
    }
    return areas;
  }
}
