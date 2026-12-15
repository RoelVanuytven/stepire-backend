package be.stepire.scoreservice.repository;

import be.stepire.scoreservice.dto.MunicipalityTotal;
import be.stepire.scoreservice.dto.PlayerTotal;
import be.stepire.scoreservice.model.StreetOwner;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/** Leest en schrijft de eigenaar per straat. */
public interface StreetOwnerRepository extends JpaRepository<StreetOwner, String> {

  /**
   * Lengte van alle straten van een speler: zijn rijk.
   *
   * @param playerId de speler
   * @return de som in meter, 0 als hij geen straten heeft
   */
  @Query("select coalesce(sum(o.lengthMeters), 0) from StreetOwner o where o.playerId = :playerId")
  long sumLengthByPlayerId(@Param("playerId") String playerId);

  /**
   * Het rijk van een speler per gemeente.
   *
   * @param playerId de speler
   * @return per gemeente de lengte van zijn straten
   */
  @Query(
      "select new be.stepire.scoreservice.dto.MunicipalityTotal(o.municipalityId, sum(o.lengthMeters))"
          + " from StreetOwner o where o.playerId = :playerId group by o.municipalityId")
  List<MunicipalityTotal> sumLengthPerMunicipalityByPlayerId(@Param("playerId") String playerId);

  /**
   * Rijk per speler in één straat: enkel de eigenaar, met de lengte van de straat.
   *
   * @param streetId de straat
   * @return de eigenaar met de lengte, of een lege lijst als de straat vrij is
   */
  @Query(
      "select new be.stepire.scoreservice.dto.PlayerTotal(o.playerId, sum(o.lengthMeters))"
          + " from StreetOwner o where o.streetId = :areaId group by o.playerId")
  List<PlayerTotal> sumLengthPerPlayerInStreet(@Param("areaId") String streetId);

  /**
   * Rijk per speler in een deelgemeente.
   *
   * @param districtId de deelgemeente
   * @return per speler de lengte van zijn straten daar
   */
  @Query(
      "select new be.stepire.scoreservice.dto.PlayerTotal(o.playerId, sum(o.lengthMeters))"
          + " from StreetOwner o where o.districtId = :areaId group by o.playerId")
  List<PlayerTotal> sumLengthPerPlayerInDistrict(@Param("areaId") String districtId);

  /**
   * Rijk per speler in een gemeente.
   *
   * @param municipalityId de gemeente
   * @return per speler de lengte van zijn straten daar
   */
  @Query(
      "select new be.stepire.scoreservice.dto.PlayerTotal(o.playerId, sum(o.lengthMeters))"
          + " from StreetOwner o where o.municipalityId = :areaId group by o.playerId")
  List<PlayerTotal> sumLengthPerPlayerInMunicipality(@Param("areaId") String municipalityId);

  /**
   * Het rijk van elk van deze spelers.
   *
   * @param playerIds de spelers
   * @return per speler de lengte van zijn straten (spelers zonder straten ontbreken)
   */
  @Query(
      "select new be.stepire.scoreservice.dto.PlayerTotal(o.playerId, sum(o.lengthMeters))"
          + " from StreetOwner o where o.playerId in :playerIds group by o.playerId")
  List<PlayerTotal> sumLengthPerPlayer(@Param("playerIds") Collection<String> playerIds);

  /**
   * Rijk per speler in een provincie.
   *
   * @param provinceId de provincie
   * @return per speler zijn lengte
   */
  @Query(
      "select new be.stepire.scoreservice.dto.PlayerTotal(o.playerId, sum(o.lengthMeters))"
          + " from StreetOwner o where o.provinceId = :areaId group by o.playerId")
  List<PlayerTotal> sumLengthPerPlayerInProvince(@Param("areaId") String provinceId);

  /**
   * Rijk per speler in het hele land.
   *
   * @return per speler zijn lengte
   */
  @Query(
      "select new be.stepire.scoreservice.dto.PlayerTotal(o.playerId, sum(o.lengthMeters))"
          + " from StreetOwner o group by o.playerId")
  List<PlayerTotal> sumLengthPerPlayerInCountry();

  /**
   * Vult de provincie in bij eigenaars van een gemeente (aanvulling van oude rijen).
   *
   * @param municipalityId de gemeente
   * @param provinceId de provincie
   * @return aantal rijen
   */
  @Transactional
  @Modifying
  @Query(
      "update StreetOwner o set o.provinceId = :provinceId"
          + " where o.municipalityId = :municipalityId and o.provinceId is null")
  int fillProvince(
      @Param("municipalityId") String municipalityId, @Param("provinceId") String provinceId);

  /**
   * Hoeveel straten van de speler zijn.
   *
   * @param playerId de speler
   * @return aantal straten
   */
  long countByPlayerId(String playerId);
}
