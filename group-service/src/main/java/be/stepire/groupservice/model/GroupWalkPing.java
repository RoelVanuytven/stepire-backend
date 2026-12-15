package be.stepire.groupservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * De plaats van een deelnemer in één minuut van een groepswandeling. Tabel {@code group_walk_ping}.
 * Per speler per minuut één rij (de laatste plaats telt).
 */
@Entity
@Table(
    name = "group_walk_ping",
    uniqueConstraints = @UniqueConstraint(columnNames = {"group_walk_id", "player_id", "minute"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupWalkPing {

  /** Intern databank-id. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "group_walk_id", nullable = false)
  private GroupWalk groupWalk;

  @Column(name = "player_id", nullable = false, length = 36)
  private String playerId;

  /** Begin van de minuut (UTC). */
  @Column(nullable = false)
  private Instant minute;

  @Column(nullable = false)
  private double lat;

  @Column(nullable = false)
  private double lon;
}
