package be.stepire.mapservice.repository;

import be.stepire.mapservice.dto.MunicipalityLength;
import be.stepire.mapservice.model.Street;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Leest en schrijft straten. */
public interface StreetRepository extends JpaRepository<Street, Long> {

  /**
   * Hoe breed (in lengtegraden) een straat hoogstens is. Een straat ligt binnen één deelgemeente;
   * de breedste Belgische gemeente is ±0,35°.
   */
  double MAX_STREET_SPAN_DEGREES = 0.5;

  /**
   * Alle straten waarvan de rechthoek het gevraagde gebied raakt, met hun deelgemeente, op naam.
   *
   * <p>In twee stappen: eerst de sleutels via de index {@code idx_street_bounds} ({@link
   * #findIdsInBounds}), daarna de straten zelf met hun deelgemeente ({@link #findWithDistrict}).
   * Met heel België (±175.000 straten) koos MySQL voor één gewone vraag zelf een volledige scan van
   * de tabel (1,4 tot 4,5 s per vak); met de index en enkel de sleutels blijft het enkele
   * milliseconden.
   *
   * @param minLon westelijke rand van het gebied
   * @param minLat zuidelijke rand
   * @param maxLon oostelijke rand
   * @param maxLat noordelijke rand
   * @return de straten, op naam
   */
  default List<Street> findInBounds(double minLon, double minLat, double maxLon, double maxLat) {
    List<Long> ids =
        findIdsInBounds(minLon - MAX_STREET_SPAN_DEGREES, minLon, minLat, maxLon, maxLat);
    return ids.isEmpty() ? List.of() : findWithDistrict(ids);
  }

  /**
   * De sleutels van de straten in een gebied, verplicht via de index {@code idx_street_bounds}: de
   * ondergrens op {@code min_lon} houdt de strook smal en de andere drie kolommen staan in dezelfde
   * index, zodat MySQL enkel de rijen leest die echt in het gebied liggen.
   *
   * @param lowestMinLon kleinste {@code min_lon} die een straat in het gebied kan hebben
   * @param minLon westelijke rand
   * @param minLat zuidelijke rand
   * @param maxLon oostelijke rand
   * @param maxLat noordelijke rand
   * @return de sleutels ({@code id})
   */
  @Query(
      value =
          "select s.id from street s force index (idx_street_bounds)"
              + " where s.min_lon >= :lowestMinLon and s.min_lon <= :maxLon"
              + " and s.max_lon >= :minLon and s.min_lat <= :maxLat and s.max_lat >= :minLat",
      nativeQuery = true)
  List<Long> findIdsInBounds(
      @Param("lowestMinLon") double lowestMinLon,
      @Param("minLon") double minLon,
      @Param("minLat") double minLat,
      @Param("maxLon") double maxLon,
      @Param("maxLat") double maxLat);

  /**
   * Straten op sleutel, met hun deelgemeente (in één vraag), op naam.
   *
   * @param ids sleutels ({@code id})
   * @return de straten, op naam
   */
  @Query(
      "select s from Street s join fetch s.district where s.id in :ids order by s.name, s.streetId")
  List<Street> findWithDistrict(@Param("ids") Collection<Long> ids);

  /**
   * Alle straten van één gemeente (voor offline gebruik in de app).
   *
   * @param municipalityId de gemeente
   * @return de straten, op naam
   */
  @Query(
      "select s from Street s join fetch s.district d where d.municipalityId = :municipalityId"
          + " order by s.name, s.streetId")
  List<Street> findByMunicipality(@Param("municipalityId") String municipalityId);

  /**
   * Wist alle straten van één gemeente (voor het opnieuw inladen).
   *
   * @param municipalityId sleutel van de gemeente
   */
  /**
   * Eén straat met haar deelgemeente.
   *
   * @param streetId publieke sleutel
   * @return de straat, als ze bestaat
   */
  @Query("select s from Street s join fetch s.district where s.streetId = :streetId")
  Optional<Street> findByStreetId(@Param("streetId") String streetId);

  /**
   * Een reeks straten met hun deelgemeente.
   *
   * @param streetIds publieke sleutels
   * @return de straten die bestaan
   */
  @Query("select s from Street s join fetch s.district where s.streetId in :streetIds")
  List<Street> findByStreetIdIn(@Param("streetIds") Collection<String> streetIds);

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query(
      "delete from Street s where s.districtId in"
          + " (select d.id from District d where d.municipalityId = :municipalityId)")
  void deleteByMunicipality(@Param("municipalityId") String municipalityId);

  /**
   * De totale stratenlengte per gemeente (voor "x% van Balen" in het profiel).
   *
   * @return per gemeente de som van de lengtes
   */
  @Query(
      "select new be.stepire.mapservice.dto.MunicipalityLength(d.municipalityId, sum(s.lengthMeters))"
          + " from Street s join s.district d group by d.municipalityId")
  List<MunicipalityLength> sumLengthPerMunicipality();
}
