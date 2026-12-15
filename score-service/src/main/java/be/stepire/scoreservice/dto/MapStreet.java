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
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MapStreet(
    String streetId,
    String name,
    String districtId,
    String municipalityId,
    int lengthMeters,
    List<List<List<Double>>> lines) {}
