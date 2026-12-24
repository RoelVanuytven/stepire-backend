package be.stepire.walkservice.repository;

import be.stepire.walkservice.model.Walk;
import be.stepire.walkservice.model.WalkStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.repository.MongoRepository;

/** Leest en schrijft wandelingen in MongoDB. */
public interface WalkRepository extends MongoRepository<Walk, String> {

  /**
   * Eén wandeling van één speler.
   *
   * @param walkId sleutel van de wandeling
   * @param playerId de speler
   * @return de wandeling, of leeg als ze niet bestaat of van iemand anders is
   */
  Optional<Walk> findByWalkIdAndPlayerId(String walkId, String playerId);

  /**
   * De wandeling van een speler die op dat moment begon, om dezelfde wandeling geen twee keer te
   * bewaren (sinds 0.20.0).
   *
   * @param playerId de speler
   * @param startedAt het begin van de wandeling
   * @return de al bewaarde wandeling, of leeg
   */
  Optional<Walk> findFirstByPlayerIdAndStartedAt(String playerId, Instant startedAt);

  /**
   * Alle wandelingen van een speler.
   *
   * @param playerId de speler
   * @param sort volgorde
   * @return de wandelingen
   */
  List<Walk> findByPlayerId(String playerId, Sort sort);

  /**
   * Wandelingen van een speler waarvan de naam de zoektekst bevat (hoofdletters tellen niet).
   * Spring Data maakt hier zelf een veilige zoekopdracht van: tekens als . of * in de zoektekst
   * hebben geen speciale betekenis.
   *
   * @param playerId de speler
   * @param name zoektekst
   * @param sort volgorde
   * @return de gevonden wandelingen
   */
  List<Walk> findByPlayerIdAndNameContainingIgnoreCase(String playerId, String name, Sort sort);

  /**
   * Wandelingen waarvan de punten nog berekend moeten worden.
   *
   * @param status altijd PENDING
   * @return die wandelingen
   */
  List<Walk> findByStatus(WalkStatus status);

  /**
   * Wist alle wandelingen van een speler (account verwijderd).
   *
   * @param playerId de speler
   * @return het aantal gewiste wandelingen
   */
  long deleteByPlayerId(String playerId);

  /**
   * Gescoorde wandelingen die hun ruwe GPS-punten nog hebben (om in te korten), 100 per keer.
   *
   * @param status altijd {@link WalkStatus#SCORED}
   * @return hoogstens 100 wandelingen
   */
  List<Walk> findFirst100ByStatusAndPointsIsNotNull(WalkStatus status);
}
