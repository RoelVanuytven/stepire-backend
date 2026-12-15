package be.stepire.mapservice.repository;

import be.stepire.mapservice.model.Municipality;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/** Leest en schrijft gemeenten. */
public interface MunicipalityRepository extends JpaRepository<Municipality, String> {

  /**
   * Alle gemeenten waarvan de straten ingeladen zijn, op naam.
   *
   * @return de ingeladen gemeenten
   */
  List<Municipality> findByLoadedAtIsNotNullOrderByNameAsc();

  /**
   * Zijn de straten van deze gemeente al ingeladen?
   *
   * @param id sleutel van de gemeente
   * @return true als de gemeente bestaat en ingeladen is
   */
  boolean existsByIdAndLoadedAtIsNotNull(String id);

  /**
   * Alle gemeenten op naam (ook die nog wachten).
   *
   * @return alle gemeenten
   */
  List<Municipality> findAllByOrderByNameAsc();

  /**
   * Zoekt een gemeente op haar NIS-code.
   *
   * @param nisCode de NIS-code
   * @return de gemeente, of leeg
   */
  Optional<Municipality> findByNisCode(String nisCode);

  /**
   * Telt de gemeenten met een NIS-code (om te weten of de lijst van België binnen is).
   *
   * @return het aantal
   */
  long countByNisCodeIsNotNull();

  /**
   * Gemeenten die (opnieuw) ingeladen moeten worden: nog nooit, of met oudere inlaadregels.
   *
   * @param version de huidige versie van de inlaadregels
   * @return de kandidaten (zonder volgorde)
   */
  @Query(
      "select m from Municipality m where m.nisCode is not null and (m.loadedAt is null"
          + " or m.loaderVersion is null or m.loaderVersion < :version)")
  List<Municipality> findLoadCandidates(@Param("version") int version);

  /**
   * Gemeenten waarvan de straten nog ontbreken en waarvan het kader het gebied raakt.
   *
   * @param minLon kleinste lengtegraad van het gebied
   * @param minLat kleinste breedtegraad
   * @param maxLon grootste lengtegraad
   * @param maxLat grootste breedtegraad
   * @return de wachtende gemeenten in dat gebied
   */
  @Query(
      "select m from Municipality m where m.loadedAt is null and m.minLon <= :maxLon"
          + " and m.maxLon >= :minLon and m.minLat <= :maxLat and m.maxLat >= :minLat")
  List<Municipality> findWaitingInBounds(
      @Param("minLon") double minLon,
      @Param("minLat") double minLat,
      @Param("maxLon") double maxLon,
      @Param("maxLat") double maxLat);

  /**
   * De eerstvolgende ingeladen gemeente voor de straatverhalen: nog nooit, of het langst geleden.
   *
   * @return de gemeente, of leeg als er geen ingeladen gemeente is
   */
  Optional<Municipality> findFirstByLoadedAtIsNotNullOrderByStoriesAtAscNameAsc();

  /**
   * Noteert een poging om in te laden (enkel deze twee kolommen).
   *
   * @param id de gemeente
   * @param at tijdstip van de poging
   */
  @Transactional
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query(
      "update Municipality m set m.loadAttempts = coalesce(m.loadAttempts, 0) + 1,"
          + " m.lastAttemptAt = :at where m.id = :id")
  void markAttempt(@Param("id") String id, @Param("at") Instant at);

  /**
   * Zet wachtende gemeenten vooraan in de rij (enkel als ze er nog niet stonden).
   *
   * @param ids de gemeenten
   * @param at tijdstip van de vraag
   */
  @Transactional
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query(
      "update Municipality m set m.requestedAt = :at"
          + " where m.id in :ids and m.requestedAt is null and m.loadedAt is null")
  void markRequested(@Param("ids") Collection<String> ids, @Param("at") Instant at);

  /**
   * Noteert wanneer de straatverhalen van een gemeente opgehaald zijn.
   *
   * @param id de gemeente
   * @param at het tijdstip (bij een mislukking iets vroeger, zodat het sneller opnieuw gebeurt)
   */
  @Transactional
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("update Municipality m set m.storiesAt = :at where m.id = :id")
  void markStories(@Param("id") String id, @Param("at") Instant at);

  /**
   * Werkt een bestaande gemeente bij met de lijst van België. Het midden verandert enkel zolang de
   * straten er nog niet zijn (daarna komt het uit de echte grens).
   *
   * @param id de gemeente
   * @param name naam
   * @param province provincie
   * @param nisCode NIS-code
   * @param minLon kader: kleinste lengtegraad
   * @param minLat kader: kleinste breedtegraad
   * @param maxLon kader: grootste lengtegraad
   * @param maxLat kader: grootste breedtegraad
   */
  @Transactional
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query(
      "update Municipality m set m.name = :name, m.province = :province, m.nisCode = :nisCode,"
          + " m.minLon = :minLon, m.minLat = :minLat, m.maxLon = :maxLon, m.maxLat = :maxLat,"
          + " m.centerLon = case when m.loadedAt is null then (:minLon + :maxLon) / 2"
          + " else m.centerLon end,"
          + " m.centerLat = case when m.loadedAt is null then (:minLat + :maxLat) / 2"
          + " else m.centerLat end where m.id = :id")
  void updateFromCatalog(
      @Param("id") String id,
      @Param("name") String name,
      @Param("province") String province,
      @Param("nisCode") String nisCode,
      @Param("minLon") double minLon,
      @Param("minLat") double minLat,
      @Param("maxLon") double maxLon,
      @Param("maxLat") double maxLat);
}
