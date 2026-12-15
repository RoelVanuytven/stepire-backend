package be.stepire.weatherservice.service;

import be.stepire.weatherservice.exception.WeatherSourceException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Component;

/**
 * Leest één pixel uit een radartegel. Een radartegel is doorzichtig waar de radar niets ziet en
 * gekleurd waar er neerslag is: we kijken dus enkel of de pixel doorzichtig is.
 */
@Component
public class PngPixelReader {

  /**
   * Is de pixel (deels) gekleurd?
   *
   * @param png de tegel als PNG
   * @param x kolom
   * @param y rij
   * @return true als de pixel niet volledig doorzichtig is (= neerslag)
   * @throws WeatherSourceException als de tegel geen bruikbare PNG is
   */
  public boolean isColoured(byte[] png, int x, int y) {
    BufferedImage image;
    try {
      image = ImageIO.read(new ByteArrayInputStream(png));
    } catch (IOException ex) {
      throw new WeatherSourceException("Tegel niet leesbaar", ex);
    }
    if (image == null || !image.getColorModel().hasAlpha()) {
      throw new WeatherSourceException("Tegel is geen PNG met doorzichtigheid", null);
    }
    int alpha = image.getRGB(x, y) >>> 24;
    return alpha > 0;
  }
}
