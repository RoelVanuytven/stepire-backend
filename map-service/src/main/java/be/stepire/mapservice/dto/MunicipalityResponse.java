package be.stepire.mapservice.dto;

import java.util.List;

/**
 * Een gemeente zoals de app ze krijgt.
 *
 * @param municipalityId sleutel, bv. balen
 * @param name naam
 * @param center midden van de gemeente als [lon, lat]
 * @param districts de deelgemeenten, op naam
 */
public record MunicipalityResponse(
    String municipalityId, String name, List<Double> center, List<DistrictResponse> districts) {}
