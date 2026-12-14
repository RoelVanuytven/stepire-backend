package be.stepire.mapservice.dto;

/**
 * Een deelgemeente zoals de app ze krijgt.
 *
 * @param districtId sleutel, bv. balen-olmen
 * @param name naam
 */
public record DistrictResponse(String districtId, String name) {}
