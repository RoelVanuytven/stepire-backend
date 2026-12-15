package be.stepire.scoreservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Tellers per speler voor de badges. Tabel {@code player_stats}. */
@Entity
@Table(name = "player_stats")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlayerStats {

  @Id
  @Column(name = "player_id", length = 36)
  private String playerId;

  /** Wandelingen met regenbonus. */
  @Column(name = "rain_walks", nullable = false)
  private int rainWalks;

  /** Wandelingen met vriesbonus. */
  @Column(name = "frost_walks", nullable = false)
  private int frostWalks;

  /** Groepswandelingen met groepsbonus. */
  @Column(name = "group_walks", nullable = false)
  private int groupWalks;

  /** Straten die hij (bijna) volledig wandelde (90%). */
  @Column(name = "full_streets", nullable = false)
  private int fullStreets;

  /** Gevonden schatkisten. */
  @Column(nullable = false)
  private int treasures;

  /** Keren in een gouden straat gewandeld. */
  @Column(name = "golden_streets", nullable = false)
  private int goldenStreets;

  /** Verdiende schilden. */
  @Column(name = "shields_earned", nullable = false)
  private int shieldsEarned;

  /** Goedgekeurde voorstellen voor straatverhalen; null bij spelers van vóór 0.13.0. */
  @Column(name = "stories_approved")
  private Integer storiesApproved;
}
