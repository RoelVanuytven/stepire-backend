package be.stepire.groupservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Een groepswandeling van een groep. Tabel {@code group_walk}. Wie meedoet, staat in {@link
 * GroupWalkParticipant}; de plaatsen om de minuut in {@link GroupWalkPing}.
 */
@Entity
@Table(name = "group_walk", indexes = @Index(name = "idx_group_walk_code", columnList = "code"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupWalk {

  /** Intern databank-id. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Publieke sleutel (UUID). */
  @Column(name = "group_walk_id", nullable = false, unique = true, length = 36)
  private String groupWalkId;

  /** De groep. */
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "group_id", nullable = false)
  private WalkGroup group;

  /** Wie de groepswandeling startte. */
  @Column(name = "host_player_id", nullable = false, length = 36)
  private String hostPlayerId;

  /** Code van 6 tekens om mee te wandelen. */
  @Column(nullable = false, length = 6)
  private String code;

  @Column(name = "started_at", nullable = false)
  private Instant startedAt;

  /** Wanneer ze afgesloten werd, of null zolang ze loopt. */
  @Column(name = "ended_at")
  private Instant endedAt;
}
