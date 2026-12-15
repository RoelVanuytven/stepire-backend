package be.stepire.weatherservice.controller;

import be.stepire.weatherservice.dto.WalkWeatherRequest;
import be.stepire.weatherservice.dto.WeatherBonusResponse;
import be.stepire.weatherservice.service.WeatherBonusService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Interne endpoints voor de walk-service. De gateway stuurt {@code /api/internal/**} nooit door.
 */
@RestController
@RequestMapping("/api/internal/weather")
@RequiredArgsConstructor
public class InternalWeatherController {

  private final WeatherBonusService weatherBonusService;

  /**
   * De weerbonus van een wandeling.
   *
   * @param request het midden van de wandeling en haar begin en einde
   * @return de bonus met de metingen
   */
  @PostMapping("/walk-bonus")
  public WeatherBonusResponse walkBonus(@Valid @RequestBody WalkWeatherRequest request) {
    return weatherBonusService.forWalk(request);
  }
}
