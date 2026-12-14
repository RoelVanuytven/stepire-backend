package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.GeoBounds;
import be.stepire.mapservice.exception.BboxTooLargeException;
import be.stepire.mapservice.exception.InvalidBboxException;
import org.springframework.stereotype.Component;

/**
 * Leest en controleert de parameter {@code bbox} ("minLon,minLat,maxLon,maxLat").
 *
 * <p>Het gebied mag hoogstens ongeveer 7 op 7 kilometer zijn. De app vraagt vakken van ongeveer één
 * kilometer, dus dat is ruim genoeg.
 */
@Component
public class BboxParser {

  /** Grootste toegelaten breedte in graden lengte (ongeveer 7 km op onze breedtegraad). */
  static final double MAX_LON_SPAN = 0.10;

  /** Grootste toegelaten hoogte in graden breedte (ongeveer 7 km). */
  static final double MAX_LAT_SPAN = 0.065;

  /**
   * Zet de tekst om naar een rechthoek.
   *
   * @param bbox de tekst uit het verzoek
   * @return de rechthoek
   * @throws InvalidBboxException als de tekst geen geldige rechthoek is
   * @throws BboxTooLargeException als het gebied te groot is
   */
  public GeoBounds parse(String bbox) {
    if (bbox == null || bbox.isBlank()) {
      throw new InvalidBboxException("De parameter bbox ontbreekt");
    }
    String[] parts = bbox.split(",");
    if (parts.length != 4) {
      throw new InvalidBboxException(
          "bbox moet vier getallen bevatten: minLon,minLat,maxLon,maxLat");
    }
    double[] values = new double[4];
    for (int i = 0; i < 4; i++) {
      values[i] = parseNumber(parts[i]);
    }
    GeoBounds bounds = new GeoBounds(values[0], values[1], values[2], values[3]);
    validate(bounds);
    return bounds;
  }

  private double parseNumber(String text) {
    try {
      double value = Double.parseDouble(text.trim());
      if (Double.isNaN(value) || Double.isInfinite(value)) {
        throw new InvalidBboxException("bbox bevat een ongeldig getal");
      }
      return value;
    } catch (NumberFormatException ex) {
      throw new InvalidBboxException("bbox bevat iets dat geen getal is");
    }
  }

  private void validate(GeoBounds bounds) {
    boolean lonInRange = bounds.minLon() >= -180 && bounds.maxLon() <= 180;
    boolean latInRange = bounds.minLat() >= -90 && bounds.maxLat() <= 90;
    if (!lonInRange || !latInRange) {
      throw new InvalidBboxException("bbox ligt buiten de wereldkaart");
    }
    if (bounds.minLon() >= bounds.maxLon() || bounds.minLat() >= bounds.maxLat()) {
      throw new InvalidBboxException("bbox: de kleinste waarde moet voor de grootste staan");
    }
    boolean tooWide = bounds.maxLon() - bounds.minLon() > MAX_LON_SPAN;
    boolean tooHigh = bounds.maxLat() - bounds.minLat() > MAX_LAT_SPAN;
    if (tooWide || tooHigh) {
      throw new BboxTooLargeException();
    }
  }
}
