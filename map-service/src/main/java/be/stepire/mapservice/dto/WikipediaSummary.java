package be.stepire.mapservice.dto;

/**
 * Het begin van een Wikipedia-artikel.
 *
 * @param text de inleiding
 * @param url link naar het artikel
 */
public record WikipediaSummary(String text, String url) {}
