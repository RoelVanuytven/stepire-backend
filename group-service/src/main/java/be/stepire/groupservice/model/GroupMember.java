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
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Een speler die lid is van een groep. Tabel {@code group_member}. Een speler kan maar één keer lid
 * zijn van dezelfde groep.
 */
@Entity
@Table(
    name = "group_member",
    uniqueConstraints = @UniqueConstraint(columnNames = {"group_id", "player_id"}),
    indexes = @Index(name = "idx_group_member_player", columnList = "player_id"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupMember {

  /** Intern databank-id. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** De groep (binnen deze service mag dat wel een foreign key zijn). */
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "group_id", nullable = false)
  private WalkGroup group;

  /** De speler (UUID uit de auth-service). */
  @Column(name = "player_id", nullable = false, length = 36)
  private String playerId;

  /** Wanneer de speler aansloot. */
  @Column(name = "joined_at", nullable = false)
  private Instant joinedAt;
}
