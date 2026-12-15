package be.stepire.scoreservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Schild en reeks actieve dagen van een speler. Tabel {@code player_shield}. De nachtelijke taak
 * werkt dit bij; {@code checkedDay} zorgt dat een dag nooit twee keer telt.
 */
@Entity
@Table(name = "player_shield")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlayerShield {

  @Id
  @Column(name = "player_id", length = 36)
  private String playerId;

  /** Actieve dagen op rij, tot en met {@code checkedDay}. */
  @Column(name = "streak_days", nullable = false)
  private int streakDays;

  /** De speler heeft een schild klaarliggen. */
  @Column(name = "has_shield", nullable = false)
  private boolean hasShield;

  /** De laatste dag die de nachtelijke taak verwerkte. */
  @Column(name = "checked_day")
  private LocalDate checkedDay;
}
