package be.stepire.weatherservice.service;

import be.stepire.weatherservice.config.WeatherProperties;
import be.stepire.weatherservice.dto.RadarFrame;
import be.stepire.weatherservice.dto.RadarResponse;
import be.stepire.weatherservice.exception.RadarUnavailableException;
import be.stepire.weatherservice.exception.WeatherSourceException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Het nieuwste radarbeeld van LibreWXR als tegels voor de kaart. De app haalt de tegels zelf bij
 * LibreWXR (gratis, CC-BY-4.0); wij geven enkel het adres van het nieuwste beeld.
 */
@Service
@RequiredArgsConstructor
public class RadarService {

  /** Bronvermelding (verplicht bij CC-BY-4.0). */
  public static final String ATTRIBUTION = "Radar: LibreWXR (CC-BY-4.0)";

  private final LibreWxrClient libreWxrClient;
  private final WeatherProperties properties;

  /**
   * Het nieuwste radarbeeld.
   *
   * @return adres van de tegels, tijd en bron
   * @throws RadarUnavailableException als LibreWXR niet antwoordt
   */
  public RadarResponse latest() {
    try {
      List<RadarFrame> frames = libreWxrClient.frames();
      RadarFrame newest = frames.getLast();
      String url =
          "%s/256/{z}/{x}/{y}/%d/1_0.png"
              .formatted(newest.path(), properties.libreWxrColorScheme());
      return new RadarResponse(url, newest.time(), ATTRIBUTION);
    } catch (WeatherSourceException ex) {
      throw new RadarUnavailableException();
    }
  }
}
