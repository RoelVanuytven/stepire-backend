package be.stepire.mapservice.dto;

import java.util.List;

/**
 * Naar wie een straat genoemd is en op welke dagen ze jarig is.
 *
 * @param title de naamgever
 * @param anniversaries de dagen
 */
public record StreetDates(String title, List<Anniversary> anniversaries) {}
