package be.stepire.authservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Een melding van een ongepaste spelersnaam. Tabel {@code player_report}. Per melder en speler één
 * melding; een beheerder bekijkt ze in de databank.
 */
@Entity
@Table(
    name = "player_report",
    uniqueConstraints = @UniqueConstraint(columnNames = {"reporter_id", "reported_id"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlayerReport {

  /** Intern databank-id. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Wie meldt. */
  @Column(name = "reporter_id", nullable = false, length = 36)
  private String reporterId;

  /** Wie gemeld wordt. */
  @Column(name = "reported_id", nullable = false, length = 36)
  private String reportedId;

  /** De naam op het moment van melden. */
  @Column(name = "player_name", nullable = false, length = 40)
  private String playerName;

  /** Waarom (optioneel). */
  @Column(length = 200)
  private String reason;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
