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

/**
 * Een gemeente van het speelgebied (Balen, Mol, Geel). Tabel {@code municipality}.
 *
 * <p>De sleutel is een leesbare naam in kleine letters (bv. {@code balen}). Die blijft gelijk als
 * de straten opnieuw ingeladen worden, zodat andere services ernaar kunnen verwijzen.
 */
@Entity
@Table(name = "municipality")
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
}
