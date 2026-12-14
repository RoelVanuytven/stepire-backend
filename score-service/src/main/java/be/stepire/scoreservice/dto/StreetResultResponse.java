package be.stepire.scoreservice.dto;

/**
 * Een straat in het resultaat van een wandeling.
 *
 * @param streetId sleutel van de straat
 * @param name straatnaam
 * @param points punten in deze straat
 * @param conquered true als de speler door deze wandeling eigenaar werd
 */
public record StreetResultResponse(String streetId, String name, int points, boolean conquered) {}
