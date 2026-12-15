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
 */
public record MunicipalityResponse(
    String municipalityId,
    String name,
    List<Double> center,
    List<DistrictResponse> districts,
    long totalLengthMeters,
    String provinceId) {}
