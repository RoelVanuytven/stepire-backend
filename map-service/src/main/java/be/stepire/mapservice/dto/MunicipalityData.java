package be.stepire.mapservice.dto;

import java.util.List;

/**
 * Alles wat Overpass over één gemeente teruggaf, omgezet naar onze eigen vorm.
 *
 * @param bounds rechthoek rond de gemeentegrens
 * @param boundary de grens van de gemeente (stukken lijn; sinds 0.17.0 voor de grensregel)
 * @param districts de deelgemeenten (altijd minstens één)
 * @param ways alle stukken weg met een naam
 */
public record MunicipalityData(
    GeoBounds bounds,
    List<List<GeoPoint>> boundary,
    List<DistrictArea> districts,
    List<RawWay> ways) {}
