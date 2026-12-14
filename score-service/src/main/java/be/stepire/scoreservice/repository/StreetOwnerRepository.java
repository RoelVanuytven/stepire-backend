package be.stepire.scoreservice.repository;

import be.stepire.scoreservice.model.StreetOwner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
}
