package be.stepire.groupservice.repository;

import be.stepire.groupservice.dto.GroupCount;
import be.stepire.groupservice.model.GroupMember;
import be.stepire.groupservice.model.WalkGroup;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Leest en schrijft lidmaatschappen. */
public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

  /**
   * De leden van een groep, wie het eerst aansloot eerst.
   *
   * @param group de groep
   * @return de leden
   */
  List<GroupMember> findByGroupOrderByJoinedAtAsc(WalkGroup group);

  /**
   * Het lidmaatschap van één speler in één groep.
   *
   * @param group de groep
   * @param playerId de speler
   * @return het lidmaatschap, of leeg
   */
  Optional<GroupMember> findByGroupAndPlayerId(WalkGroup group, String playerId);

  /**
   * Aantal leden per groep, in één query voor een hele lijst.
   *
   * @param ids interne id's van de groepen
   * @return per groep het aantal leden
   */
  @Query(
      "select new be.stepire.groupservice.dto.GroupCount(m.group.id, count(m))"
          + " from GroupMember m where m.group.id in :ids group by m.group.id")
  List<GroupCount> countPerGroup(@Param("ids") Collection<Long> ids);

  /**
   * In welke van deze groepen is de speler lid?
   *
   * @param playerId de speler
   * @param ids interne id's van de groepen
   * @return de interne id's van zijn groepen
   */
  @Query("select m.group.id from GroupMember m where m.playerId = :playerId and m.group.id in :ids")
  List<Long> groupIdsOfMember(
      @Param("playerId") String playerId, @Param("ids") Collection<Long> ids);

  /**
   * Wist alle leden van een groep (voor het verwijderen van de groep).
   *
   * @param group de groep
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("delete from GroupMember m where m.group = :group")
  void deleteByGroup(@Param("group") WalkGroup group);

  /**
   * Wist alle lidmaatschappen van een speler (zijn account is verwijderd).
   *
   * @param playerId de speler
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("delete from GroupMember m where m.playerId = :playerId")
  void deleteByPlayerId(@Param("playerId") String playerId);
}
