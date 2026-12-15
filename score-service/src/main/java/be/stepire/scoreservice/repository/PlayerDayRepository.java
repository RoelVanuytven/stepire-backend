package be.stepire.scoreservice.repository;

import be.stepire.scoreservice.dto.PlayerTotal;
import be.stepire.scoreservice.model.PlayerDay;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

  /**
   * Punten per speler tussen twee dagen (grenzen inbegrepen).
   *
   * @param playerIds de spelers
   * @param from eerste dag
   * @param to laatste dag
   * @return per speler zijn punten (spelers zonder punten ontbreken)
   */
  @Query(
      "select new be.stepire.scoreservice.dto.PlayerTotal(d.playerId, sum(coalesce(d.points, 0)))"
          + " from PlayerDay d where d.playerId in :playerIds and d.day between :from and :to"
          + " group by d.playerId")
  List<PlayerTotal> sumPointsBetween(
      @Param("playerIds") Collection<String> playerIds,
      @Param("from") LocalDate from,
      @Param("to") LocalDate to);
}
