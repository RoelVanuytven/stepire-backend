package be.stepire.mapservice.dto;

import java.util.List;

/**
 * Een deelgemeente met haar grens, zoals ze uit OpenStreetMap komt.
 *
 * @param districtId eigen sleutel, bv. balen-olmen
 * @param name naam van de deelgemeente
 * @param boundary de grens als losse stukken lijn (de volgorde speelt geen rol)
 */
public record DistrictArea(String districtId, String name, List<List<GeoPoint>> boundary) {}
