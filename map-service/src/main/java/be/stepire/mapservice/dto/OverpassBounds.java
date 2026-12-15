package be.stepire.mapservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Kader rond een element in een antwoord van Overpass ({@code out bb}). De namen volgen Overpass.
 *
 * @param minlat kleinste breedtegraad
 * @param minlon kleinste lengtegraad
 * @param maxlat grootste breedtegraad
 * @param maxlon grootste lengtegraad
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OverpassBounds(double minlat, double minlon, double maxlat, double maxlon) {

  /**
   * Zet om naar onze eigen vorm.
   *
   * @return het kader als {@link GeoBounds}
   */
  public GeoBounds toGeoBounds() {
    return new GeoBounds(minlon, minlat, maxlon, maxlat);
  }
}
