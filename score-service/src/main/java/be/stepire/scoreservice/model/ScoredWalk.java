package be.stepire.scoreservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Een wandeling die al punten opleverde. Tabel {@code scored_walk}.
 *
 * <p>Stuurt de walk-service dezelfde wandeling nog eens (bv. omdat het antwoord te laat kwam), dan
 * geven we het bewaarde resultaat terug in plaats van de punten opnieuw te tellen.
 */
@Entity
@Table(name = "scored_walk")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScoredWalk {

  /** Sleutel van de wandeling (uit de walk-service). */
  @Id
  @Column(name = "walk_id", length = 36)
  private String walkId;

  /** De speler. */
  @Column(name = "player_id", nullable = false, length = 36)
  private String playerId;

  /** Het resultaat als JSON. */
  @Column(name = "result_json", nullable = false, columnDefinition = "MEDIUMTEXT")
  private String resultJson;

  /** Wanneer de punten berekend werden. */
  @Column(name = "scored_at", nullable = false)
  private Instant scoredAt;
}
