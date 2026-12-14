package be.stepire.mapservice.dto;

import java.util.List;

/**
 * Een samengestelde straat, klaar om te bewaren.
 *
 * @param streetId publieke sleutel, bv. balen-olmen-kerkstraat
 * @param districtId sleutel van de deelgemeente
 * @param name straatnaam
 * @param lengthMeters totale lengte in meter
 * @param lines de lijnen van de straat
 * @param bounds rechthoek rond de straat
 * @param osmIds id's van de wegen in OpenStreetMap
 */
public record StreetDraft(
    String streetId,
    String districtId,
    String name,
    int lengthMeters,
    List<List<GeoPoint>> lines,
    GeoBounds bounds,
    List<Long> osmIds) {}
