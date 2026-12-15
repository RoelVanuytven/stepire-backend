package be.stepire.mapservice.dto;

import java.util.List;

/**
 * Een gemeente zoals de app ze krijgt.
 *
 * @param municipalityId sleutel, bv. balen
 * @param name naam
 * @param center midden van de gemeente als [lon, lat]
 * @param districts de deelgemeenten, op naam
 * @param totalLengthMeters totale lengte van alle straten van de gemeente (sinds 0.7.0)
 * @param provinceId provincie (slug, bv. antwerpen)
 * @param loaded true als de straten ingeladen zijn; false = staat nog in de wachtrij (sinds 0.17.0)
 * @param bounds kader rond de gemeente als [minLon, minLat, maxLon, maxLat], of null (sinds 0.17.0)
 */
public record MunicipalityResponse(
    String municipalityId,
    String name,
    List<Double> center,
    List<DistrictResponse> districts,
    long totalLengthMeters,
    String provinceId,
    boolean loaded,
    List<Double> bounds) {}
