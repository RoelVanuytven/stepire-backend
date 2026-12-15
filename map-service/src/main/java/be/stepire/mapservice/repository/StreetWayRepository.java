package be.stepire.mapservice.repository;

import be.stepire.mapservice.model.StreetWay;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Leest en schrijft welke gemeente welke weg heeft. */
public interface StreetWayRepository extends JpaRepository<StreetWay, Long> {

  /**
   * De wegen uit de lijst die al bij een andere gemeente horen.
   *
   * @param osmIds de OSM-id's van de wegen
   * @param municipalityId de gemeente die nu ingeladen wordt
   * @return de OSM-id's die een andere gemeente al heeft
   */
  @Query(
      "select w.osmId from StreetWay w"
          + " where w.osmId in :osmIds and w.municipalityId <> :municipalityId")
  List<Long> findClaimedElsewhere(
      @Param("osmIds") Collection<Long> osmIds, @Param("municipalityId") String municipalityId);

  /**
   * Wist alle wegen van een gemeente (voor ze opnieuw ingeladen wordt).
   *
   * @param municipalityId de gemeente
   */
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("delete from StreetWay w where w.municipalityId = :municipalityId")
  void deleteByMunicipality(@Param("municipalityId") String municipalityId);
}
