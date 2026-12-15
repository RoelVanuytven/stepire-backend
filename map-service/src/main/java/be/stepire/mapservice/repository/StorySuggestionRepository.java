package be.stepire.mapservice.repository;

import be.stepire.mapservice.model.StorySuggestion;
import be.stepire.mapservice.model.SuggestionStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** De voorstellen voor straatverhalen. */
public interface StorySuggestionRepository extends JpaRepository<StorySuggestion, Long> {

  /**
   * Heeft de speler al een voorstel in deze stand voor de straat?
   *
   * @param streetId de straat
   * @param playerId de speler
   * @param status de stand
   * @return ja of nee
   */
  boolean existsByStreetIdAndPlayerIdAndStatus(
      String streetId, String playerId, SuggestionStatus status);

  /**
   * De voorstellen in een stand, de oudste eerst.
   *
   * @param status de stand
   * @return de voorstellen
   */
  List<StorySuggestion> findByStatusOrderByCreatedAtAsc(SuggestionStatus status);

  /**
   * Wist alle voorstellen van een speler (account verwijderd).
   *
   * @param playerId de speler
   */
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("delete from StorySuggestion s where s.playerId = :playerId")
  void deleteByPlayerId(@Param("playerId") String playerId);
}
