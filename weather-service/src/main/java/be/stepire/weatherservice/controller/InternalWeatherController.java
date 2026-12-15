package be.stepire.weatherservice.controller;

import be.stepire.weatherservice.dto.SourceCheckResponse;
import be.stepire.weatherservice.dto.WalkWeatherRequest;
import be.stepire.weatherservice.dto.WeatherBonusResponse;
import be.stepire.weatherservice.service.SourceCheckService;
import be.stepire.weatherservice.service.WeatherBonusService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Interne endpoints voor de walk-service. De gateway stuurt {@code /api/internal/**} nooit door.
 */
@RestController
@RequestMapping("/api/internal/weather")
@RequiredArgsConstructor
public class InternalWeatherController {

  private final WeatherBonusService weatherBonusService;
  private final SourceCheckService sourceCheckService;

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

  /**
   * Controleert elke weerbron apart (voor de rooktest op de server).
   *
   * @param lat breedtegraad
   * @param lon lengtegraad
   * @return per bron OK, FOUT of OVERGESLAGEN
   */
  @GetMapping("/sources")
  public List<SourceCheckResponse> sources(@RequestParam double lat, @RequestParam double lon) {
    return sourceCheckService.check(lat, lon);
  }
}
