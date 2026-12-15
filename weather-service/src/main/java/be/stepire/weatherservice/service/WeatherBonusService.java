package be.stepire.weatherservice.service;

import be.stepire.weatherservice.config.WeatherProperties;
import be.stepire.weatherservice.dto.RainReading;
import be.stepire.weatherservice.dto.TemperatureReading;
import be.stepire.weatherservice.dto.WalkWeatherRequest;
import be.stepire.weatherservice.dto.WeatherBonus;
import be.stepire.weatherservice.dto.WeatherBonusResponse;
import be.stepire.weatherservice.exception.InvalidLocationException;
import be.stepire.weatherservice.mapper.WeatherBonusMapper;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * De regels van de weerbonus.
 *
 * <ul>
 *   <li>Regen (radar): x1,5.
 *   <li>Vrieskou (kouder dan 0 °C): x1,5.
 *   <li>Hoogstens één bonus tegelijk; regen gaat voor.
 *   <li>Geen bonus bij hitte: we belonen niemand om bij gevaarlijke hitte buiten te gaan.
 *   <li>Weet geen enkele bron het, dan is er geen bonus (de wandeling telt gewoon).
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class WeatherBonusService {

  private final RainService rainService;
  private final TemperatureService temperatureService;
  private final WeatherBonusMapper mapper;
  private final WeatherProperties properties;
  private final Clock clock;

  /**
   * De weerbonus van nu (voor de app, bv. op het opnamescherm).
   *
   * @param lat breedtegraad
   * @param lon lengtegraad
   * @return de bonus met de metingen
   */
  public WeatherBonusResponse now(Double lat, Double lon) {
    if (lat == null || lon == null || Math.abs(lat) > 90 || Math.abs(lon) > 180) {
      throw new InvalidLocationException();
    }
    Instant now = clock.instant();
    return decide(
        rainService.rainDuring(lat, lon, now, now),
        temperatureService.temperatureAt(lat, lon, now));
  }

  /**
   * De weerbonus van een wandeling (voor de walk-service).
   *
   * @param request plaats en tijd van de wandeling
   * @return de bonus met de metingen
   */
  public WeatherBonusResponse forWalk(WalkWeatherRequest request) {
    Instant from = request.startedAt();
    Instant to = request.endedAt().isBefore(from) ? from : request.endedAt();
    Instant middle = from.plus(Duration.between(from, to).dividedBy(2));
    return decide(
        rainService.rainDuring(request.lat(), request.lon(), from, to),
        temperatureService.temperatureAt(request.lat(), request.lon(), middle));
  }

  private WeatherBonusResponse decide(
      Optional<RainReading> rain, Optional<TemperatureReading> temperature) {
    WeatherBonus bonus = WeatherBonus.NONE;
    if (rain.map(RainReading::raining).orElse(false)) {
      bonus = WeatherBonus.RAIN;
    } else if (temperature
        .map(reading -> reading.celsius() < properties.frostBelowCelsius())
        .orElse(false)) {
      bonus = WeatherBonus.FROST;
    }
    return mapper.toResponse(bonus, rain, temperature);
  }
}
