package be.stepire.weatherservice.controller;

import be.stepire.weatherservice.dto.RadarResponse;
import be.stepire.weatherservice.dto.WeatherBonusResponse;
import be.stepire.weatherservice.service.RadarService;
import be.stepire.weatherservice.service.WeatherBonusService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Weerbonus en radarbeeld voor de app. De gateway zet {@code /weather/**} om naar {@code
 * /api/weather/**} en laat enkel verzoeken met een geldig token door.
 */
@RestController
@RequestMapping("/api/weather")
@RequiredArgsConstructor
public class WeatherController {

  private final WeatherBonusService weatherBonusService;
  private final RadarService radarService;

  /**
   * De weerbonus van nu op een plaats.
   *
   * @param lat breedtegraad
   * @param lon lengtegraad
   * @return de bonus met de metingen
   */
  @GetMapping("/bonus")
  public WeatherBonusResponse bonus(
      @RequestParam(required = false) Double lat, @RequestParam(required = false) Double lon) {
    return weatherBonusService.now(lat, lon);
  }

  /**
   * Het nieuwste radarbeeld als tegels voor de kaart.
   *
   * @return adres van de tegels, tijd en bron
   */
  @GetMapping("/radar")
  public RadarResponse radar() {
    return radarService.latest();
  }
}
