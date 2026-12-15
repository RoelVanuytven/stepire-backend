package be.stepire.mapservice.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import java.util.List;

/**
 * Een straat zoals de app ze krijgt.
 *
 * <p>{@code lines} staat al als JSON in de databank en gaat ongewijzigd in het antwoord ({@link
 * JsonRawValue}): zo hoeven we niet duizenden punten te ontleden en weer op te bouwen.
 *
 * @param streetId publieke sleutel
 * @param name straatnaam
 * @param districtId sleutel van de deelgemeente
 * @param municipalityId sleutel van de gemeente (voor de rankings van de score-service)
 * @param lengthMeters lengte in meter
 * @param lines lijst van lijnen; elke lijn is een lijst [lon, lat]-punten
 * @param ownerName naam van de eigenaar, of null als de straat nog vrij is (vanaf fase 4)
 * @param ownerColor kleur van de eigenaar als #RRGGBB, of null
 * @param provinceId provincie (slug, bv. antwerpen) voor de rankings
 * @param golden de straat is vandaag goud (x3 punten)
 * @param birthday de straat is vandaag jarig (x3 of x5), anders null
 * @param anniversaries alle dagen waarop de straat jarig is, of null
 */
public record StreetResponse(
    String streetId,
    String name,
    String districtId,
    String municipalityId,
    int lengthMeters,
    @JsonRawValue String lines,
    String ownerName,
    String ownerColor,
    String provinceId,
    boolean golden,
    StreetBirthday birthday,
    List<Anniversary> anniversaries) {}
