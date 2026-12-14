package be.stepire.scoreservice.repository;

import be.stepire.scoreservice.model.ScoredWalk;
import org.springframework.data.jpa.repository.JpaRepository;

/** Onthoudt welke wandelingen al punten opleverden. */
public interface ScoredWalkRepository extends JpaRepository<ScoredWalk, String> {

  /**
   * Wist de wandelingen van een speler.
   *
   * @param playerId de speler
   */
  void deleteByPlayerId(String playerId);
}
