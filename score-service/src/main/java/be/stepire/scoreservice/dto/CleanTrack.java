package be.stepire.scoreservice.dto;

import java.util.List;

/**
 * Het spoor na het wegfilteren: enkel de stukken die meetellen.
 *
 * @param segments de stukken
 * @param distanceMeters hun totale lengte
 */
public record CleanTrack(List<TrackSegment> segments, double distanceMeters) {}
