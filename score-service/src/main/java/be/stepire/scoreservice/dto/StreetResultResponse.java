package be.stepire.scoreservice.dto;

/**
 * Een straat in het resultaat van een wandeling.
 *
 * @param streetId sleutel van de straat
 * @param name straatnaam
 * @param points punten in deze straat
 * @param conquered true als de speler door deze wandeling eigenaar werd
 * @param coveragePercent hoeveel procent van de straat deze wandeling bedekte (0–100); null bij
 *     wandelingen van vóór 0.7.0
 */
public record StreetResultResponse(
    String streetId, String name, int points, boolean conquered, Integer coveragePercent) {}
