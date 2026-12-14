package be.stepire.mapservice.repository;

import be.stepire.mapservice.model.District;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Leest en schrijft deelgemeenten. */
public interface DistrictRepository extends JpaRepository<District, String> {

  /**
   * Alle deelgemeenten, op naam.
   *
   * @return de deelgemeenten
   */
  List<District> findAllByOrderByNameAsc();

  /**
   * Wist de deelgemeenten van één gemeente (voor het opnieuw inladen). Eerst de straten wissen.
   *
   * @param municipalityId sleutel van de gemeente
   */
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("delete from District d where d.municipalityId = :municipalityId")
  void deleteByMunicipality(@Param("municipalityId") String municipalityId);
}
