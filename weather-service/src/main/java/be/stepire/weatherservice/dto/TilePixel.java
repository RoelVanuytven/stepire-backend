package be.stepire.weatherservice.dto;

/**
 * Een pixel in een kaarttegel (Web Mercator, zoals OpenStreetMap en LibreWXR).
 *
 * @param zoom zoomniveau
 * @param tileX kolom van de tegel
 * @param tileY rij van de tegel
 * @param pixelX kolom binnen de tegel (0-255)
 * @param pixelY rij binnen de tegel (0-255)
 */
public record TilePixel(int zoom, int tileX, int tileY, int pixelX, int pixelY) {}
