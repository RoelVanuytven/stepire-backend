package be.stepire.scoreservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * De huidige eigenaar van een straat. Tabel {@code street_owner}.
 *
 * <p>Dit kan ook berekend worden uit {@link StreetScore}, maar de kaart vraagt de eigenaars van
 * tientallen straten tegelijk op: een aparte tabel houdt dat snel.
 */
@Entity
@Table(
    name = "street_owner",
    indexes = @Index(name = "idx_street_owner_player", columnList = "player_id"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StreetOwner {

  /** De straat (sleutel uit de map-service). */
  @Id
  @Column(name = "street_id", length = 200)
  private String streetId;

  /** De eigenaar (UUID uit de auth-service). */
  @Column(name = "player_id", nullable = false, length = 36)
  private String playerId;

  /** Punten van de eigenaar in deze straat. */
  @Column(nullable = false)
  private int points;

  /** Lengte van de straat in meter: telt mee in het rijk van de eigenaar. */
  @Column(name = "length_meters", nullable = false)
  private int lengthMeters;

  /** Sinds wanneer deze speler de eigenaar is. */
  @Column(nullable = false)
  private Instant since;
}
