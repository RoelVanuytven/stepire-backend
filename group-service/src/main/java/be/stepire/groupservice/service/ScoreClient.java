package be.stepire.groupservice.service;

import be.stepire.groupservice.dto.MonthTotalsRequest;
import be.stepire.groupservice.dto.PlayerMonthTotal;
import be.stepire.groupservice.exception.ScoreUnavailableException;
import java.time.YearMonth;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Vraagt punten per maand en het rijk van spelers aan de score-service (intern). */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScoreClient {

  private final RestClient scoreRestClient;

  /**
   * De totalen van deze spelers in deze maand.
   *
   * @param playerIds de spelers
   * @param month de maand
   * @return per speler zijn totalen
   * @throws ScoreUnavailableException als de score-service niet antwoordt
   */
  public Map<String, PlayerMonthTotal> monthTotals(Collection<String> playerIds, YearMonth month) {
    if (playerIds.isEmpty()) {
      return Map.of();
    }
    try {
      PlayerMonthTotal[] result =
          scoreRestClient
              .post()
              .uri("/api/internal/players/month-totals")
              .contentType(MediaType.APPLICATION_JSON)
              .body(new MonthTotalsRequest(List.copyOf(playerIds), month.toString()))
              .retrieve()
              .body(PlayerMonthTotal[].class);
      return result == null
          ? Map.of()
          : List.of(result).stream()
              .collect(Collectors.toMap(PlayerMonthTotal::playerId, Function.identity()));
    } catch (RestClientException ex) {
      log.warn("Maandtotalen ophalen mislukt: {}", ex.getMessage());
      throw new ScoreUnavailableException();
    }
  }
}
