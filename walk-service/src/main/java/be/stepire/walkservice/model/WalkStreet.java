package be.stepire.walkservice.model;

/**
 * Een straat waarin de wandeling punten opleverde. Deel van een {@link Walk}-document.
 *
 * @param streetId sleutel van de straat (uit de map-service)
 * @param name straatnaam
 * @param points punten in deze straat
 * @param conquered true als de speler door deze wandeling eigenaar werd
 * @param coveragePercent hoeveel procent van de straat de wandeling bedekte (0–100); null bij
 *     wandelingen van vóór 0.7.0
 */
public record WalkStreet(
    String streetId, String name, int points, boolean conquered, Integer coveragePercent) {}
