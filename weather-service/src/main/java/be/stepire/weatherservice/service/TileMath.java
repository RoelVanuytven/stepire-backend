package be.stepire.weatherservice.service;

import be.stepire.weatherservice.dto.TilePixel;
import org.springframework.stereotype.Component;

/**
 * Rekent een plaats om naar een pixel in een kaarttegel (Web Mercator, de verdeling van
 * OpenStreetMap). Op zoom z bestaat de wereld uit 2^z x 2^z tegels van 256 x 256 pixels.
 */
@Component
public class TileMath {

  /** Breedte en hoogte van een tegel in pixels. */
  public static final int TILE_SIZE = 256;

  /**
   * De tegel en de pixel waarin een plaats valt.
   *
   * @param lat breedtegraad
   * @param lon lengtegraad
   * @param zoom zoomniveau
   * @return tegel en pixel
   */
  public TilePixel pixelOf(double lat, double lon, int zoom) {
    double tiles = Math.pow(2, zoom);
    double x = (lon + 180) / 360 * tiles;
    double latRad = Math.toRadians(lat);
    double y = (1 - Math.log(Math.tan(latRad) + 1 / Math.cos(latRad)) / Math.PI) / 2 * tiles;
    int tileX = (int) Math.floor(x);
    int tileY = (int) Math.floor(y);
    return new TilePixel(zoom, tileX, tileY, pixel(x - tileX), pixel(y - tileY));
  }

  private int pixel(double fraction) {
    return Math.min(TILE_SIZE - 1, Math.max(0, (int) Math.floor(fraction * TILE_SIZE)));
  }
}
