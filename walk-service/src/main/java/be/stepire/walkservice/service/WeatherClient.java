package be.stepire.walkservice.service;

import be.stepire.walkservice.dto.WalkWeatherRequest;
import be.stepire.walkservice.dto.WeatherBonusResponse;
import be.stepire.walkservice.model.GpsPointValue;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Vraagt de weerbonus van een wandeling aan de weather-service: regende of vroor het tijdens de
 * wandeling, op haar middelste GPS-punt?
 *
 * <p>De weerbonus is een extraatje: antwoordt de weather-service niet (plat, te traag, onbekend
 * antwoord), dan is de bonus NONE en gaat de wandeling gewoon door.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WeatherClient {

  /** Geen bonus. */
  public static final String NONE = "NONE";

  private static final Set<String> KNOWN = Set.of("NONE", "RAIN", "FROST");

  private final RestClient weatherRestClient;

  /**
   * De weerbonus van een wandeling.
   *
   * @param points de GPS-punten (minstens één)
   * @param startedAt begin van de wandeling
   * @param endedAt einde van de wandeling
   * @return NONE, RAIN of FROST
   */
  public String bonusFor(List<GpsPointValue> points, Instant startedAt, Instant endedAt) {
    if (points == null || points.isEmpty()) {
      return NONE;
    }
    GpsPointValue middle = points.get(points.size() / 2);
    try {
      WeatherBonusResponse response =
          weatherRestClient
              .post()
              .uri("/api/internal/weather/walk-bonus")
              .contentType(MediaType.APPLICATION_JSON)
              .body(new WalkWeatherRequest(middle.lat(), middle.lon(), startedAt, endedAt))
              .retrieve()
              .body(WeatherBonusResponse.class);
      if (response == null || !KNOWN.contains(response.bonus())) {
        return NONE;
      }
      return response.bonus();
    } catch (RestClientException ex) {
      log.warn("Weerbonus niet beschikbaar, dus geen bonus: {}", ex.getMessage());
      return NONE;
    }
  }
}
