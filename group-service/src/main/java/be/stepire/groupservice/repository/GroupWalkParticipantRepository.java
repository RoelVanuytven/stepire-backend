package be.stepire.groupservice.repository;

import be.stepire.groupservice.model.GroupWalk;
import be.stepire.groupservice.model.GroupWalkParticipant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Deelnemers van groepswandelingen. */
public interface GroupWalkParticipantRepository extends JpaRepository<GroupWalkParticipant, Long> {

  /**
   * De deelnemers, wie eerst kwam eerst.
   *
   * @param groupWalk de groepswandeling
   * @return de deelnemers
   */
  List<GroupWalkParticipant> findByGroupWalkOrderByJoinedAtAsc(GroupWalk groupWalk);

  /**
   * Doet de speler mee?
   *
   * @param groupWalk de groepswandeling
   * @param playerId de speler
   * @return true als hij meedoet
   */
  boolean existsByGroupWalkAndPlayerId(GroupWalk groupWalk, String playerId);

  /**
   * Wist de deelnemers van deze groepswandelingen.
   *
   * @param walks de groepswandelingen
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("delete from GroupWalkParticipant p where p.groupWalk in :walks")
  void deleteByGroupWalkIn(@Param("walks") Collection<GroupWalk> walks);

  /**
   * Wist alle deelnames van een speler (account verwijderd).
   *
   * @param playerId de speler
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("delete from GroupWalkParticipant p where p.playerId = :playerId")
  void deleteByPlayerId(@Param("playerId") String playerId);
}
