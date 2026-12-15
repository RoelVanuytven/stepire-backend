package be.stepire.scoreservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Een straat met een rond jubileum, zoals de map-service ze geeft.
 *
 * @param streetId de straat
 * @param streetName naam van de straat
 * @param municipalityId gemeente
 * @param title naar wie of wat de straat genoemd is
 * @param kind GEBOORTE, STERFDAG, FEESTDAG of GEBEURTENIS
 * @param years hoeveel jaar
 * @param multiplier 5
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MapJubilee(
    String streetId,
    String streetName,
    String municipalityId,
    String title,
    String kind,
    Integer years,
    int multiplier) {}
