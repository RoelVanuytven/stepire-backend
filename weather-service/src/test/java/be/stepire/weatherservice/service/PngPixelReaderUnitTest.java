package be.stepire.weatherservice.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.weatherservice.exception.WeatherSourceException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Unit tests: neerslag in een radartegel = een gekleurde pixel. */
class PngPixelReaderUnitTest {

  private final PngPixelReader reader = new PngPixelReader();

  /**
   * Een tegel met één blauwe pixel op (10, 20); de rest is doorzichtig.
   *
   * @param type soort afbeelding
   * @return de PNG
   */
  static byte[] tile(int type) throws IOException {
    BufferedImage image = new BufferedImage(256, 256, type);
    image.setRGB(10, 20, 0xFF3060C0);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ImageIO.write(image, "png", out);
    return out.toByteArray();
  }

  @Test
  void testColouredPixelIsPrecipitation() throws IOException {
    byte[] png = tile(BufferedImage.TYPE_INT_ARGB);

    assertTrue(reader.isColoured(png, 10, 20));
    assertFalse(reader.isColoured(png, 11, 20));
  }

  @Test
  void testImageWithoutTransparencyIsRefused() throws IOException {
    byte[] png = tile(BufferedImage.TYPE_INT_RGB);

    assertThrows(WeatherSourceException.class, () -> reader.isColoured(png, 10, 20));
  }

  @Test
  void testNoImageIsRefused() {
    assertThrows(
        WeatherSourceException.class, () -> reader.isColoured("geen png".getBytes(), 0, 0));
  }
}
