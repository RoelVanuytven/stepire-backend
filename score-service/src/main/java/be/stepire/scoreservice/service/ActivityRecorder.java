package be.stepire.scoreservice.service;

import be.stepire.scoreservice.model.PlayerDay;
import be.stepire.scoreservice.repository.PlayerDayRepository;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Houdt bij hoeveel meter een speler per dag in de straten wandelde (actieve dagen). */
@Service
@RequiredArgsConstructor
public class ActivityRecorder {

  private final PlayerDayRepository dayRepository;

  /**
   * Telt meters bij de dag van een speler.
   *
   * @param playerId de speler
   * @param day de dag (tijdzone van de regels)
   * @param meters meters in de straten
   */
  public void record(String playerId, LocalDate day, int meters) {
    if (meters <= 0) {
      return;
    }
    PlayerDay row =
        dayRepository
            .findByPlayerIdAndDay(playerId, day)
            .orElseGet(() -> PlayerDay.builder().playerId(playerId).day(day).build());
    row.setMeters(row.getMeters() + meters);
    dayRepository.save(row);
  }

  /**
   * Meters van een speler op een dag.
   *
   * @param playerId de speler
   * @param day de dag
   * @return meters (0 als hij niet wandelde)
   */
  public int metersOn(String playerId, LocalDate day) {
    return dayRepository.findByPlayerIdAndDay(playerId, day).map(PlayerDay::getMeters).orElse(0);
  }
}
