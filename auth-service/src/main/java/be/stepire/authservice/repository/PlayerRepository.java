package be.stepire.authservice.repository;

import be.stepire.authservice.model.Player;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Leest en bewaart spelers. Spring Data maakt de query's op basis van de methodenamen. */
public interface PlayerRepository extends JpaRepository<Player, Long> {

  /**
   * Zoekt een speler op e-mailadres (om in te loggen).
   *
   * @param email e-mailadres in kleine letters
   * @return de speler, als die bestaat
   */
  Optional<Player> findByEmail(String email);

  /**
   * Zoekt een speler op zijn publieke sleutel (uit het token).
   *
   * @param playerId UUID van de speler
   * @return de speler, als die bestaat
   */
  Optional<Player> findByPlayerId(String playerId);

  /**
   * Bestaat er al een account met dit e-mailadres?
   *
   * @param email e-mailadres in kleine letters
   * @return true als het adres al gebruikt is
   */
  boolean existsByEmail(String email);

  /**
   * Bestaat deze spelersnaam al? Hoofd- en kleine letters tellen als hetzelfde.
   *
   * @param playerName de gevraagde spelersnaam
   * @return true als de naam al gebruikt is
   */
  boolean existsByPlayerNameIgnoreCase(String playerName);

  /**
   * Zoekt een speler op zijn spelersnaam (hoofd- en kleine letters tellen als hetzelfde).
   *
   * @param playerName de spelersnaam
   * @return de speler, als die bestaat
   */
  Optional<Player> findByPlayerNameIgnoreCase(String playerName);

  /**
   * Meerdere spelers tegelijk (voor de namen en kleuren op de kaart).
   *
   * @param playerIds de publieke sleutels
   * @return de gevonden spelers
   */
  List<Player> findByPlayerIdIn(Collection<String> playerIds);
}
