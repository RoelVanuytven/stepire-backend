package be.stepire.scoreservice.service;

import be.stepire.scoreservice.model.PlayerStats;
import be.stepire.scoreservice.repository.PlayerStatsRepository;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Werkt de tellers voor de badges bij. */
@Service
@RequiredArgsConstructor
public class StatsRecorder {

  private final PlayerStatsRepository statsRepository;

  /**
   * Past de tellers van een speler aan.
   *
   * @param playerId de speler
   * @param change wat er verandert
   */
  public void update(String playerId, Consumer<PlayerStats> change) {
    PlayerStats stats =
        statsRepository
            .findById(playerId)
            .orElseGet(() -> PlayerStats.builder().playerId(playerId).build());
    change.accept(stats);
    statsRepository.save(stats);
  }

  /**
   * De tellers van een speler (allemaal 0 als hij nog niets deed).
   *
   * @param playerId de speler
   * @return de tellers
   */
  public PlayerStats of(String playerId) {
    return statsRepository
        .findById(playerId)
        .orElseGet(() -> PlayerStats.builder().playerId(playerId).build());
  }
}
