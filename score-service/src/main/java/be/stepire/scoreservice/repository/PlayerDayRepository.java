package be.stepire.scoreservice.repository;

import be.stepire.scoreservice.model.PlayerDay;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Gewandelde meters per speler per dag. */
public interface PlayerDayRepository extends JpaRepository<PlayerDay, Long> {

  /**
   * De meters van een speler op een dag.
   *
   * @param playerId de speler
   * @param day de dag
   * @return de rij, als hij die dag wandelde
   */
  Optional<PlayerDay> findByPlayerIdAndDay(String playerId, LocalDate day);

  /**
   * Wist alles van een speler (account verwijderd).
   *
   * @param playerId de speler
   */
  void deleteByPlayerId(String playerId);
}
