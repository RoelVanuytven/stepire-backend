package be.stepire.scoreservice.repository;

import be.stepire.scoreservice.dto.PlayerTotal;
import be.stepire.scoreservice.model.StreetScore;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/** Leest en schrijft de punten per speler per straat. */
public interface StreetScoreRepository extends JpaRepository<StreetScore, Long> {

  /**
   * De punten van één speler in één straat.
   *
   * @param playerId de speler
   * @param streetId de straat
   * @return de punten, of leeg als de speler er nog nooit punten haalde
   */
  Optional<StreetScore> findByPlayerIdAndStreetId(String playerId, String streetId);

  /**
   * Alle spelers met punten in een straat.
   *
   * @param streetId de straat
   * @return hun punten
   */
  List<StreetScore> findByStreetId(String streetId);

  /**
   * Alle straten waarin een speler punten heeft.
   *
   * @param playerId de speler
   * @return zijn punten per straat
   */
  List<StreetScore> findByPlayerId(String playerId);

  /**
   * Totaal aantal punten van een speler.
   *
   * @param playerId de speler
   * @return de som, 0 als er geen zijn
   */
  @Query("select coalesce(sum(s.points), 0) from StreetScore s where s.playerId = :playerId")
  long sumPointsByPlayerId(@Param("playerId") String playerId);

  /**
   * Wist alle punten van een speler.
   *
   * @param playerId de speler
   */
  void deleteByPlayerId(String playerId);

  /**
   * Welke van deze straten de speler al eens wandelde.
   *
   * @param playerId de speler
   * @param streetIds de straten
   * @return de straten waar hij punten heeft
   */
  @Query(
      "select s.streetId from StreetScore s where s.playerId = :playerId"
          + " and s.streetId in :streetIds")
  List<String> findKnownStreetIds(
      @Param("playerId") String playerId, @Param("streetIds") Collection<String> streetIds);

  /**
   * Alle spelers met punten (voor de nachtelijke taak).
   *
   * @return hun id's
   */
  @Query("select distinct s.playerId from StreetScore s where s.points > 0")
  List<String> findPlayerIdsWithPoints();

  /**
   * Alle spelers met punten in een gemeente (voor de melding van een jubileum).
   *
   * @param municipalityId de gemeente
   * @return hun id's
   */
  @Query(
      "select distinct s.playerId from StreetScore s"
          + " where s.municipalityId = :municipalityId and s.points > 0")
  List<String> findPlayerIdsInMunicipality(@Param("municipalityId") String municipalityId);

  /**
   * Punten per speler in één straat.
   *
   * @param streetId de straat
   * @return per speler zijn punten
   */
  @Query(
      "select new be.stepire.scoreservice.dto.PlayerTotal(s.playerId, sum(s.points))"
          + " from StreetScore s where s.streetId = :areaId group by s.playerId")
  List<PlayerTotal> sumPointsPerPlayerInStreet(@Param("areaId") String streetId);

  /**
   * Punten per speler in een deelgemeente.
   *
   * @param districtId de deelgemeente
   * @return per speler de som van zijn punten
   */
  @Query(
      "select new be.stepire.scoreservice.dto.PlayerTotal(s.playerId, sum(s.points))"
          + " from StreetScore s where s.districtId = :areaId group by s.playerId")
  List<PlayerTotal> sumPointsPerPlayerInDistrict(@Param("areaId") String districtId);

  /**
   * Punten per speler in een gemeente.
   *
   * @param municipalityId de gemeente
   * @return per speler de som van zijn punten
   */
  @Query(
      "select new be.stepire.scoreservice.dto.PlayerTotal(s.playerId, sum(s.points))"
          + " from StreetScore s where s.municipalityId = :areaId group by s.playerId")
  List<PlayerTotal> sumPointsPerPlayerInMunicipality(@Param("areaId") String municipalityId);

  /**
   * Punten per speler in een provincie.
   *
   * @param provinceId de provincie
   * @return per speler zijn punten
   */
  @Query(
      "select new be.stepire.scoreservice.dto.PlayerTotal(s.playerId, sum(s.points))"
          + " from StreetScore s where s.provinceId = :areaId group by s.playerId")
  List<PlayerTotal> sumPointsPerPlayerInProvince(@Param("areaId") String provinceId);

  /**
   * Punten per speler in het hele land.
   *
   * @return per speler zijn punten
   */
  @Query(
      "select new be.stepire.scoreservice.dto.PlayerTotal(s.playerId, sum(s.points))"
          + " from StreetScore s group by s.playerId")
  List<PlayerTotal> sumPointsPerPlayerInCountry();

  /**
   * Vult de provincie in bij punten van een gemeente (aanvulling van oude rijen).
   *
   * @param municipalityId de gemeente
   * @param provinceId de provincie
   * @return aantal rijen
   */
  @Transactional
  @Modifying
  @Query(
      "update StreetScore s set s.provinceId = :provinceId"
          + " where s.municipalityId = :municipalityId and s.provinceId is null")
  int fillProvince(
      @Param("municipalityId") String municipalityId, @Param("provinceId") String provinceId);
}
