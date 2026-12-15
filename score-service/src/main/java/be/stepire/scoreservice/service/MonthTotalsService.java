package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.MonthTotalsRequest;
import be.stepire.scoreservice.dto.PlayerMonthTotal;
import be.stepire.scoreservice.dto.PlayerTotal;
import be.stepire.scoreservice.repository.PlayerDayRepository;
import be.stepire.scoreservice.repository.StreetOwnerRepository;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Punten per maand en rijk van een lijst spelers (voor de ranking van de verenigingen). */
@Service
@RequiredArgsConstructor
public class MonthTotalsService {

  private final PlayerDayRepository dayRepository;
  private final StreetOwnerRepository ownerRepository;

  /**
   * De totalen van elke gevraagde speler (ook 0).
   *
   * @param request spelers en maand
   * @return per speler, in dezelfde volgorde
   */
  @Transactional(readOnly = true)
  public List<PlayerMonthTotal> totals(MonthTotalsRequest request) {
    if (request.playerIds().isEmpty()) {
      return List.of();
    }
    YearMonth month = YearMonth.parse(request.month());
    Map<String, Long> points =
        toMap(
            dayRepository.sumPointsBetween(
                request.playerIds(), month.atDay(1), month.atEndOfMonth()));
    Map<String, Long> empire = toMap(ownerRepository.sumLengthPerPlayer(request.playerIds()));
    return request.playerIds().stream()
        .distinct()
        .map(id ->
            new PlayerMonthTotal(id, points.getOrDefault(id, 0L), empire.getOrDefault(id, 0L)))
        .toList();
  }

  private static Map<String, Long> toMap(List<PlayerTotal> totals) {
    return totals.stream()
        .collect(Collectors.toMap(PlayerTotal::playerId, t -> t.total() == null ? 0 : t.total()));
  }
}
