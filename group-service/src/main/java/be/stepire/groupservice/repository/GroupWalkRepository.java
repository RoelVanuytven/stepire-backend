package be.stepire.groupservice.repository;

import be.stepire.groupservice.model.GroupWalk;
import be.stepire.groupservice.model.WalkGroup;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Groepswandelingen. */
public interface GroupWalkRepository extends JpaRepository<GroupWalk, Long> {

  /**
   * Eén groepswandeling op haar publieke sleutel.
   *
   * @param groupWalkId de sleutel
   * @return de groepswandeling, of leeg
   */
  Optional<GroupWalk> findByGroupWalkId(String groupWalkId);

  /**
   * De lopende groepswandeling van een groep (niet afgesloten, gestart na {@code since}).
   *
   * @param group de groep
   * @param since vroegste start (nu min de maximale duur)
   * @return de nieuwste, of leeg
   */
  Optional<GroupWalk> findFirstByGroupAndEndedAtIsNullAndStartedAtAfterOrderByStartedAtDesc(
      WalkGroup group, Instant since);

  /**
   * De lopende groepswandeling met deze code.
   *
   * @param code de code
   * @param since vroegste start
   * @return de nieuwste, of leeg
   */
  Optional<GroupWalk> findFirstByCodeAndEndedAtIsNullAndStartedAtAfterOrderByStartedAtDesc(
      String code, Instant since);

  /**
   * Alle groepswandelingen van een groep (om de groep te kunnen verwijderen).
   *
   * @param group de groep
   * @return de groepswandelingen
   */
  List<GroupWalk> findByGroup(WalkGroup group);

  /**
   * Wist de groepswandelingen van een groep.
   *
   * @param group de groep
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("delete from GroupWalk w where w.group = :group")
  void deleteByGroup(@Param("group") WalkGroup group);
}
