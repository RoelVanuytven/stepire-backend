package be.stepire.authservice.repository;

import be.stepire.authservice.model.PlayerReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Meldingen van spelersnamen. */
public interface PlayerReportRepository extends JpaRepository<PlayerReport, Long> {

  /**
   * Meldde deze speler deze naam al?
   *
   * @param reporterId de melder
   * @param reportedId de gemelde speler
   * @return true als er al een melding is
   */
  boolean existsByReporterIdAndReportedId(String reporterId, String reportedId);

  /**
   * Wist alle meldingen van en over een speler (account verwijderd).
   *
   * @param playerId de speler
   */
  @Modifying
  @Query("delete from PlayerReport r where r.reporterId = :playerId or r.reportedId = :playerId")
  void deleteAllAbout(@Param("playerId") String playerId);
}
