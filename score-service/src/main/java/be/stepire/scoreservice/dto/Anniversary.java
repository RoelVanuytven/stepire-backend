package be.stepire.scoreservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Een dag waarop een straat jarig is, zoals de map-service ze meegeeft.
 *
 * @param kind GEBOORTE, STERFDAG, FEESTDAG of GEBEURTENIS
 * @param month maand (1-12)
 * @param day dag (1-31)
 * @param year jaar, of null bij een feestdag
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Anniversary(String kind, int month, int day, Integer year) {}
