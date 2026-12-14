package be.stepire.mapservice.dto;

import java.util.List;

/**
 * Eén stuk weg uit OpenStreetMap, voor het bij een straat gevoegd wordt.
 *
 * @param osmId id van de weg in OpenStreetMap
 * @param name straatnaam
 * @param points de punten van de lijn, in volgorde
 */
public record RawWay(long osmId, String name, List<GeoPoint> points) {}
