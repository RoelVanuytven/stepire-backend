package be.stepire.scoreservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** De schatkist van één speler op één dag. Tabel {@code treasure}. */
@Entity
@Table(name = "treasure", uniqueConstraints = @UniqueConstraint(columnNames = {"player_id", "day"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Treasure {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "player_id", nullable = false, length = 36)
  private String playerId;

  @Column(nullable = false)
  private LocalDate day;

  @Column(name = "street_id", nullable = false, length = 200)
  private String streetId;

  @Column(name = "street_name", nullable = false, length = 200)
  private String streetName;

  @Column(nullable = false)
  private double lon;

  @Column(nullable = false)
  private double lat;

  /** Wanneer de speler de kist vond, of null. */
  @Column(name = "found_at")
  private Instant foundAt;
}
