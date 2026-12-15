package be.stepire.mapservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

/**
 * Een Belgische gemeente. Tabel {@code municipality}.
 *
 * <p>Sinds 0.17.0 staan alle Belgische gemeenten in deze tabel (uit de lijst van Overpass). Een
 * gemeente zonder {@code loadedAt} wacht nog in de wachtrij om haar straten in te laden.
 *
 * <p>{@code @DynamicUpdate}: bij opslaan gaan enkel de gewijzigde kolommen mee, zodat de wachtrij,
 * de lijst en de straatverhalen elkaars kolommen niet overschrijven.
 *
 * <p>De sleutel is een leesbare naam in kleine letters (bv. {@code balen}). Die blijft gelijk als
 * de straten opnieuw ingeladen worden, zodat andere services ernaar kunnen verwijzen.
 */
@Entity
@Table(name = "municipality")
@DynamicUpdate
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Municipality {

  /** Eigen sleutel, bv. {@code balen}. */
  @Id
  @Column(length = 40)
  private String id;

  /** Naam van de gemeente. */
  @Column(nullable = false, length = 80)
  private String name;

  /** Provincie. */
  @Column(length = 80)
  private String province;

  /** Midden van de gemeente (lengtegraad); de app springt hiernaartoe. */
  @Column(name = "center_lon", nullable = false)
  private double centerLon;

  /** Midden van de gemeente (breedtegraad). */
  @Column(name = "center_lat", nullable = false)
  private double centerLat;

  /** Tijdstip waarop de straten via Overpass ingeladen zijn (UTC). */
  @Column(name = "loaded_at")
  private Instant loadedAt;

  /** Officiele NIS-code (ref:INS in OpenStreetMap), bv. {@code 13003}. */
  @Column(name = "nis_code", length = 10, unique = true)
  private String nisCode;

  /** Kader rond de gemeente: kleinste lengtegraad (null tot de lijst of de straten er zijn). */
  @Column(name = "min_lon")
  private Double minLon;

  /** Kader: kleinste breedtegraad. */
  @Column(name = "min_lat")
  private Double minLat;

  /** Kader: grootste lengtegraad. */
  @Column(name = "max_lon")
  private Double maxLon;

  /** Kader: grootste breedtegraad. */
  @Column(name = "max_lat")
  private Double maxLat;

  /** Versie van de inlaadregels waarmee de straten ingeladen zijn (oudere = opnieuw inladen). */
  @Column(name = "loader_version")
  private Integer loaderVersion;

  /** Aantal mislukte pogingen sinds de laatste gelukte (voor het wachten tussen pogingen). */
  @Column(name = "load_attempts")
  private Integer loadAttempts;

  /** Laatste poging om in te laden (UTC). */
  @Column(name = "last_attempt_at")
  private Instant lastAttemptAt;

  /** Iemand speelt hier terwijl de kaart nog ontbreekt: deze gemeente gaat voor in de rij. */
  @Column(name = "requested_at")
  private Instant requestedAt;

  /** Totale lengte van de straten (bij het inladen berekend, zodat de lijst snel blijft). */
  @Column(name = "total_length_meters")
  private Long totalLengthMeters;

  /** Laatste keer dat de straatverhalen opgehaald zijn (of geprobeerd). */
  @Column(name = "stories_at")
  private Instant storiesAt;

  /**
   * Geeft aan of het kader gekend is.
   *
   * @return true als alle vier de grenzen ingevuld zijn
   */
  public boolean hasBounds() {
    return minLon != null && minLat != null && maxLon != null && maxLat != null;
  }
}
