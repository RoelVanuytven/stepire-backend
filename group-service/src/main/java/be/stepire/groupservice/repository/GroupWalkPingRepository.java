package be.stepire.groupservice.repository;

import be.stepire.groupservice.model.GroupWalk;
import be.stepire.groupservice.model.GroupWalkPing;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Plaatsen om de minuut tijdens groepswandelingen. */
public interface GroupWalkPingRepository extends JpaRepository<GroupWalkPing, Long> {

  /**
   * Alle plaatsen van een groepswandeling.
   *
   * @param groupWalk de groepswandeling
   * @return de plaatsen
   */
  List<GroupWalkPing> findByGroupWalk(GroupWalk groupWalk);

  /**
   * De plaats van een speler in één minuut.
   *
   * @param groupWalk de groepswandeling
   * @param playerId de speler
   * @param minute begin van de minuut
   * @return de plaats, of leeg
   */
  Optional<GroupWalkPing> findByGroupWalkAndPlayerIdAndMinute(
      GroupWalk groupWalk, String playerId, Instant minute);

  /**
   * Wist de plaatsen van deze groepswandelingen.
   *
   * @param walks de groepswandelingen
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("delete from GroupWalkPing p where p.groupWalk in :walks")
  void deleteByGroupWalkIn(@Param("walks") Collection<GroupWalk> walks);

  /**
   * Wist alle plaatsen van een speler (account verwijderd).
   *
   * @param playerId de speler
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("delete from GroupWalkPing p where p.playerId = :playerId")
  void deleteByPlayerId(@Param("playerId") String playerId);
}
