package be.stepire.walkservice.model;

/**
 * Een straat waarin de wandeling punten opleverde. Deel van een {@link Walk}-document.
 *
 * @param streetId sleutel van de straat (uit de map-service)
 * @param name straatnaam
 * @param points punten in deze straat
 * @param conquered true als de speler door deze wandeling eigenaar werd
 */
public record WalkStreet(String streetId, String name, int points, boolean conquered) {}
