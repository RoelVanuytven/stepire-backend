package be.stepire.scoreservice.service;

import be.stepire.scoreservice.model.StreetScore;
import be.stepire.scoreservice.repository.ScoredWalkRepository;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Wist alle punten van een speler (zijn account is verwijderd). De straten die hij bezat, gaan naar
 * de speler met de meeste punten na hem, of worden weer vrij.
 */
@Service
@RequiredArgsConstructor
public class PlayerScoreService {

  private final StreetScoreRepository scoreRepository;
  private final ScoredWalkRepository scoredWalkRepository;
  private final OwnershipService ownershipService;
  private final Clock clock;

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
    scoreRepository.flush();
    for (StreetScore score : scores) {
      ownershipService.recompute(score.getStreetId(), score.getLengthMeters(), clock.instant());
    }
  }
}
