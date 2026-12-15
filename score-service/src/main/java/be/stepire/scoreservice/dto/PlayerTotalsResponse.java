package be.stepire.scoreservice.dto;

import java.util.List;

/**
 * Rijk en punten van een speler, voor zijn profiel.
 *
 * @param empireMeters lengte van alle straten die van de speler zijn
 * @param points al zijn punten samen
 * @param municipalities zijn rijk per gemeente, grootste eerst
 * @param shield schild en actieve dagen
 */
public record PlayerTotalsResponse(
    long empireMeters, long points, List<MunicipalityTotal> municipalities, ShieldStatus shield) {}
