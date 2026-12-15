package be.stepire.weatherservice.mapper;

import be.stepire.weatherservice.config.WeatherProperties;
import be.stepire.weatherservice.dto.RainReading;
import be.stepire.weatherservice.dto.TemperatureReading;
import be.stepire.weatherservice.dto.WeatherBonus;
import be.stepire.weatherservice.dto.WeatherBonusResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Zet de beslissing en de metingen om naar het antwoord voor de app en de walk-service. */
@Component
@RequiredArgsConstructor
public class WeatherBonusMapper {

  /** Tekst als geen enkele bron antwoordde. */
  public static final String NO_SOURCE = "geen bron";

  private final WeatherProperties properties;

  /**
   * Maakt het antwoord.
   *
   * @param bonus de beslissing
   * @param rain wat de radar zei, of leeg
   * @param temperature de temperatuur, of leeg
   * @return het antwoord
   */
  public WeatherBonusResponse toResponse(
      WeatherBonus bonus, Optional<RainReading> rain, Optional<TemperatureReading> temperature) {
    List<String> sources = new ArrayList<>();
    rain.ifPresent(reading -> sources.add(reading.source()));
    temperature.ifPresent(reading -> sources.add(reading.source()));
    return new WeatherBonusResponse(
        bonus,
        bonus == WeatherBonus.NONE ? 1.0 : properties.multiplier(),
        rain.map(RainReading::raining).orElse(null),
        temperature.map(TemperatureReading::celsius).orElse(null),
        sources.isEmpty() ? NO_SOURCE : String.join(" + ", sources));
  }
}
