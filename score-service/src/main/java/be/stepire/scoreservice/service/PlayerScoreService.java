package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.RankingArea;
import be.stepire.scoreservice.dto.RankingsChangedEvent;
import be.stepire.scoreservice.dto.StreetArea;
import be.stepire.scoreservice.model.StreetScore;
import be.stepire.scoreservice.repository.GameEventRepository;
import be.stepire.scoreservice.repository.PlayerDayRepository;
import be.stepire.scoreservice.repository.PlayerShieldRepository;
import be.stepire.scoreservice.repository.PlayerStatsRepository;
import be.stepire.scoreservice.repository.PushDeviceRepository;
import be.stepire.scoreservice.repository.ScoredWalkRepository;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import be.stepire.scoreservice.repository.TreasureRepository;
import java.time.Clock;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Wist alle punten van een speler (zijn account is verwijderd). De straten die hij bezat, gaan naar
 * de speler met de meeste punten na hem, of worden weer vrij. De rankings van al zijn gebieden
 * worden daarna opnieuw opgebouwd.
 */
@Service
@RequiredArgsConstructor
public class PlayerScoreService {

  private final StreetScoreRepository scoreRepository;
  private final ScoredWalkRepository scoredWalkRepository;
  private final PlayerDayRepository dayRepository;
  private final PlayerShieldRepository shieldRepository;
  private final GameEventRepository eventRepository;
  private final TreasureRepository treasureRepository;
  private final PlayerStatsRepository statsRepository;
  private final PushDeviceRepository deviceRepository;
  private final OwnershipService ownershipService;
  private final Clock clock;
  private final ApplicationEventPublisher events;

  /**
   * Wist alles van een speler en berekent de eigenaars van zijn straten opnieuw.
   *
   * @param playerId de speler
   */
  @Transactional
  public void deleteAllOf(String playerId) {
    List<StreetScore> scores = scoreRepository.findByPlayerId(playerId);
    scoreRepository.deleteByPlayerId(playerId);
    scoredWalkRepository.deleteByPlayerId(playerId);
    dayRepository.deleteByPlayerId(playerId);
    shieldRepository.deleteById(playerId);
    eventRepository.deleteByPlayerId(playerId);
    treasureRepository.deleteByPlayerId(playerId);
    statsRepository.deleteById(playerId);
    deviceRepository.deleteByPlayerId(playerId);
    scoreRepository.flush();
    Set<RankingArea> changedAreas = new LinkedHashSet<>();
    for (StreetScore score : scores) {
      StreetArea street =
          new StreetArea(
              score.getStreetId(),
              score.getDistrictId(),
              score.getMunicipalityId(),
              score.getLengthMeters(),
              score.getProvinceId());
      ownershipService.recompute(street, clock.instant());
      changedAreas.addAll(street.rankingAreas());
    }
    if (!changedAreas.isEmpty()) {
      events.publishEvent(new RankingsChangedEvent(changedAreas));
    }
  }
}
