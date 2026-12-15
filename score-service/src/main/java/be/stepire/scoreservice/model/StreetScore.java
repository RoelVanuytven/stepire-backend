package be.stepire.scoreservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * De punten van één speler in één straat. Tabel {@code street_score}.
 *
 * <p>{@code playerId} en {@code streetId} zijn verwijzingen naar andere services (auth en map). Er
 * is geen foreign key: elke service bezit haar eigen gegevens.
 */
@Entity
@Table(
    name = "street_score",
    uniqueConstraints = @UniqueConstraint(columnNames = {"player_id", "street_id"}),
    indexes = {
      @Index(name = "idx_street_score_street", columnList = "street_id"),
      @Index(name = "idx_street_score_district", columnList = "district_id"),
      @Index(name = "idx_street_score_municipality", columnList = "municipality_id")
    })
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StreetScore {

  /** Intern databank-id. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** De speler (UUID uit de auth-service). */
  @Column(name = "player_id", nullable = false, length = 36)
  private String playerId;

  /** De straat (sleutel uit de map-service). */
  @Column(name = "street_id", nullable = false, length = 200)
  private String streetId;

  /** De deelgemeente van de straat (sleutel uit de map-service); voor de rankings. */
  @Column(name = "district_id", length = 100)
  private String districtId;

  /** De gemeente van de straat (sleutel uit de map-service); voor de rankings. */
  @Column(name = "municipality_id", length = 100)
  private String municipalityId;

  /** Provincie (slug, bv. antwerpen); null bij rijen van vóór 0.12.0 tot de aanvulling. */
  @Column(name = "province_id", length = 100)
  private String provinceId;

  /** Lengte van de straat in meter, overgenomen van de map-service. */
  @Column(name = "length_meters", nullable = false)
  private int lengthMeters;

  /** Naam van de straat (voor meldingen); null bij rijen van vóór 0.8.0. */
  @Column(name = "street_name", length = 200)
  private String streetName;

  /** Totaal aantal punten van deze speler in deze straat. */
  @Column(nullable = false)
  private int points;

  /** Wanneer de speler zijn huidige totaal bereikte; beslist bij een gelijke stand. */
  @Column(name = "reached_at", nullable = false)
  private Instant reachedAt;

  /** De dag (in België) waarop {@link #metersToday} geteld werd. */
  @Column(name = "pass_date")
  private LocalDate passDate;

  /** Meters die op {@link #passDate} al punten opleverden (hoogstens 2 x de lengte). */
  @Column(name = "meters_today", nullable = false)
  private int metersToday;
}
