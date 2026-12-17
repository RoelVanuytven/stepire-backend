package be.stepire.walkservice.model;

import java.time.Instant;

/**
 * Eén GPS-punt zoals de gsm het doorgaf. Deel van een {@link Walk}-document.
 *
 * @param lat breedtegraad
 * @param lon lengtegraad
 * @param time tijdstip van de meting (UTC)
 * @param accuracyMeters nauwkeurigheid volgens de gsm, in meter
 * @param hidden ligt in de privacyzone van de speler: telt mee voor afstand en punten, maar komt
 *     nooit in het bewaarde spoor
 */
public record GpsPointValue(
    double lat, double lon, Instant time, double accuracyMeters, boolean hidden) {

  /**
   * Een gewoon (zichtbaar) punt.
   *
   * @param lat breedtegraad
   * @param lon lengtegraad
   * @param time tijdstip van de meting (UTC)
   * @param accuracyMeters nauwkeurigheid in meter
   */
  public GpsPointValue(double lat, double lon, Instant time, double accuracyMeters) {
    this(lat, lon, time, accuracyMeters, false);
  }
}
