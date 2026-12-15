package be.stepire.groupservice.repository;

import be.stepire.groupservice.model.WalkGroup;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Leest en schrijft groepen. */
public interface WalkGroupRepository extends JpaRepository<WalkGroup, Long> {

  /**
   * Eén groep op haar publieke sleutel.
   *
   * @param groupId de sleutel
   * @return de groep, of leeg
   */
  Optional<WalkGroup> findByGroupId(String groupId);

  /**
   * Bestaat er al een groep met deze naam (zonder op hoofdletters te letten)?
   *
   * @param name de naam
   * @return true als ze al bestaat
   */
  boolean existsByNameIgnoreCase(String name);

  /**
   * Bestaat er al een andere groep met deze naam?
   *
   * @param name de naam
   * @param groupId de groep die aangepast wordt (telt niet mee)
   * @return true als een andere groep die naam heeft
   */
  boolean existsByNameIgnoreCaseAndGroupIdNot(String name, String groupId);

  /**
   * De groepen van een eigenaar.
   *
   * @param ownerId de eigenaar
   * @return zijn groepen
   */
  List<WalkGroup> findByOwnerId(String ownerId);

  /**
   * Groepen waarvan de naam een stuk tekst bevat, op naam.
   *
   * @param pattern bv. {@code %chiro%} (kleine letters)
   * @param limit hoeveel hoogstens
   * @return de groepen
   */
  @Query("select g from WalkGroup g where lower(g.name) like :pattern order by g.name")
  List<WalkGroup> search(@Param("pattern") String pattern, Limit limit);

  /**
   * Zoals {@link #search}, maar enkel groepen waar de speler lid van is.
   *
   * @param pattern bv. {@code %chiro%} (kleine letters)
   * @param playerId de speler
   * @param limit hoeveel hoogstens
   * @return de groepen
   */
  @Query(
      "select g from WalkGroup g where lower(g.name) like :pattern and exists"
          + " (select m from GroupMember m where m.group = g and m.playerId = :playerId)"
          + " order by g.name")
  List<WalkGroup> searchMine(
      @Param("pattern") String pattern, @Param("playerId") String playerId, Limit limit);
}
