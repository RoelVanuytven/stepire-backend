package be.stepire.scoreservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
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
 * Eén melding voor een speler (bv. "Fien heeft de Middenstraat veroverd"). Tabel {@code
 * game_event}.
 */
@Entity
@Table(
    name = "game_event",
    indexes = @Index(name = "idx_game_event_player", columnList = "player_id, created_at"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GameEvent {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Voor wie de melding is. */
  @Column(name = "player_id", nullable = false, length = 36)
  private String playerId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30, columnDefinition = "varchar(30)")
  private GameEventType type;

  @Column(name = "street_id", length = 200)
  private String streetId;

  @Column(name = "street_name", length = 200)
  private String streetName;

  /** De andere speler (bv. wie je straat veroverde), of null. */
  @Column(name = "other_player_id", length = 36)
  private String otherPlayerId;

  /** Punten erbij of eraf (bij een jubileum: de vermenigvuldiger), of null. */
  private Integer points;

  /** Extra uitleg, bv. "200 jaar geleden geboren: Pieter Coutereel", of null. */
  @Column(length = 300)
  private String detail;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "is_read", nullable = false)
  private boolean read;

  /** Wanneer de push verstuurd (of overgeslagen) is; null = nog niet. */
  @Column(name = "pushed_at")
  private Instant pushedAt;
}
