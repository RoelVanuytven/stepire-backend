package be.stepire.scoreservice.dto;

import java.util.List;

/**
 * Een straat omgezet naar meters, klaar om afstanden te meten.
 *
 * @param street de straat zoals de map-service ze gaf
 * @param segments de stukjes lijn als {x1, y1, x2, y2} in meter
 * @param minX westelijke rand in meter
 * @param minY zuidelijke rand
 * @param maxX oostelijke rand
 * @param maxY noordelijke rand
 */
public record ProjectedStreet(
    MapStreet street,
    List<double[]> segments,
    double minX,
    double minY,
    double maxX,
    double maxY) {}
