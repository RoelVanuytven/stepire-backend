package be.stepire.scoreservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Hoeveel meter een speler op één dag in de straten van het spel wandelde en hoeveel punten hij
 * haalde. Tabel {@code player_day}. Vanaf 500 m is het een actieve dag (1%-regel en schild); de
 * punten tellen voor de maandscore van verenigingen.
 */
@Entity
@Table(
    name = "player_day",
    uniqueConstraints = @UniqueConstraint(columnNames = {"player_id", "day"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlayerDay {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "player_id", nullable = false, length = 36)
  private String playerId;

  @Column(nullable = false)
  private LocalDate day;

  @Column(nullable = false)
  private int meters;

  /** Punten van die dag; null bij rijen van vóór 0.9.0. */
  private Integer points;
}
