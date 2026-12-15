package be.stepire.scoreservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Een gemeente zoals de map-service ze geeft (enkel wat de score-service nodig heeft).
 *
 * @param municipalityId sleutel
 * @param provinceId provincie (slug)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MapMunicipality(String municipalityId, String provinceId) {}
