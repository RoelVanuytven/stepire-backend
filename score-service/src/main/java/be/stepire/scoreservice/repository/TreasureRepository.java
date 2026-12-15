package be.stepire.scoreservice.repository;

import be.stepire.scoreservice.model.Treasure;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Schatkisten per speler per dag. */
public interface TreasureRepository extends JpaRepository<Treasure, Long> {

  /**
   * De schatkist van een speler op een dag.
   *
   * @param playerId de speler
   * @param day de dag
   * @return de kist, als die al gekozen is
   */
  Optional<Treasure> findByPlayerIdAndDay(String playerId, LocalDate day);

  /**
   * Wist alles van een speler (account verwijderd).
   *
   * @param playerId de speler
   */
  void deleteByPlayerId(String playerId);
}
