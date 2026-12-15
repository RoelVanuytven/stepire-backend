package be.stepire.scoreservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * Een gsm die pushmeldingen wil: het token van Firebase Cloud Messaging. Tabel {@code push_device}.
 * Een token hoort bij hoogstens één speler.
 */
@Entity
@Table(
    name = "push_device",
    indexes = @Index(name = "idx_push_device_player", columnList = "player_id"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushDevice {

  /** Intern databank-id. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** De speler. */
  @Column(name = "player_id", nullable = false, length = 36)
  private String playerId;

  /** Token van Firebase Cloud Messaging. */
  @Column(nullable = false, unique = true, length = 512)
  private String token;

  /** android of ios. */
  @Column(length = 20)
  private String platform;

  /** Laatst aangemeld (bij elke start van de app). */
  @Column(name = "last_seen_at", nullable = false)
  private Instant lastSeenAt;
}
