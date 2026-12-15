package be.stepire.scoreservice.repository;

import be.stepire.scoreservice.model.PushDevice;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/** De gsm's die pushmeldingen willen. */
public interface PushDeviceRepository extends JpaRepository<PushDevice, Long> {

  /**
   * Een gsm op zijn token.
   *
   * @param token het token
   * @return de gsm, als hij bestaat
   */
  Optional<PushDevice> findByToken(String token);

  /**
   * De gsm's van een speler.
   *
   * @param playerId de speler
   * @return zijn gsm's
   */
  List<PushDevice> findByPlayerId(String playerId);

  /**
   * Wist een token van een speler (afmelden).
   *
   * @param playerId de speler
   * @param token het token
   */
  @Transactional
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("delete from PushDevice d where d.playerId = :playerId and d.token = :token")
  void deleteByPlayerIdAndToken(@Param("playerId") String playerId, @Param("token") String token);

  /**
   * Wist een token (Firebase zegt dat het niet meer bestaat).
   *
   * @param token het token
   */
  @Transactional
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("delete from PushDevice d where d.token = :token")
  void deleteByToken(@Param("token") String token);

  /**
   * Wist alle gsm's van een speler (account verwijderd).
   *
   * @param playerId de speler
   */
  @Transactional
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("delete from PushDevice d where d.playerId = :playerId")
  void deleteByPlayerId(@Param("playerId") String playerId);
}
