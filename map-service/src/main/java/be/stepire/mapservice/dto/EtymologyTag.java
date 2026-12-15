package be.stepire.mapservice.dto;

/**
 * De etymologie van een straat volgens OpenStreetMap.
 *
 * @param wikidataId waarde van {@code name:etymology:wikidata} (eerste id), of null
 * @param text waarde van {@code name:etymology}, of null
 */
public record EtymologyTag(String wikidataId, String text) {}
