package be.stepire.scoreservice.repository;

import be.stepire.scoreservice.model.GameEvent;
import be.stepire.scoreservice.model.GameEventType;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Meldingen per speler. */
public interface GameEventRepository extends JpaRepository<GameEvent, Long> {

  /**
   * De nieuwste 50 meldingen van een speler.
   *
   * @param playerId de speler
   * @return nieuwste eerst
   */
  List<GameEvent> findTop50ByPlayerIdOrderByCreatedAtDescIdDesc(String playerId);

  /**
   * Hoeveel meldingen nog ongelezen zijn.
   *
   * @param playerId de speler
   * @return aantal ongelezen
   */
  long countByPlayerIdAndReadFalse(String playerId);

  /**
   * Markeert alle meldingen van een speler als gelezen.
   *
   * @param playerId de speler
   * @return aantal gewijzigde rijen
   */
  @Modifying
  @Query("update GameEvent e set e.read = true where e.playerId = :playerId and e.read = false")
  int markAllRead(@Param("playerId") String playerId);

  /**
   * Wist alles van een speler (account verwijderd).
   *
   * @param playerId de speler
   */
  void deleteByPlayerId(String playerId);

  /**
   * Kreeg de speler sinds een moment al een melding van die soort voor die straat?
   *
   * @param playerId de speler
   * @param type soort melding
   * @param streetId de straat
   * @param since vanaf
   * @return ja of nee
   */
  boolean existsByPlayerIdAndTypeAndStreetIdAndCreatedAtAfter(
      String playerId, GameEventType type, String streetId, Instant since);
}
