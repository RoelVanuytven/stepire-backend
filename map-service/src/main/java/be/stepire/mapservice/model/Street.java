package be.stepire.mapservice.model;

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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Een straat: alle stukken weg met dezelfde naam binnen één deelgemeente. Tabel {@code street}.
 *
 * <p>De vier {@code min/max}-kolommen zijn de rechthoek rond de straat. Daarmee vinden we snel alle
 * straten in het zichtbare stuk van de kaart, zonder speciale geo-functies van de databank.
 */
@Entity
@Table(
    name = "street",
    indexes = @Index(name = "idx_street_bounds", columnList = "min_lon, max_lon, min_lat, max_lat"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Street {

  /** Intern databank-id; verlaat deze service nooit. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /**
   * Publieke sleutel: deelgemeente + naam, bv. {@code balen-olmen-kerkstraat}. Blijft gelijk als de
   * straten opnieuw ingeladen worden.
   */
  @Column(name = "street_id", nullable = false, unique = true, length = 200)
  private String streetId;

  /** De deelgemeente waarin de straat ligt. */
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "district_id", nullable = false)
  private District district;

  /** Dezelfde kolom als {@link #district}, enkel om te lezen zonder de deelgemeente op te halen. */
  @Column(name = "district_id", insertable = false, updatable = false)
  private String districtId;

  /** Straatnaam. */
  @Column(nullable = false, length = 120)
  private String name;

  /** Totale lengte van alle stukken, in meter. */
  @Column(name = "length_meters", nullable = false)
  private int lengthMeters;

  /** De lijnen van de straat als JSON: een lijst van lijnen, elke lijn een lijst [lon, lat]. */
  @Column(nullable = false, columnDefinition = "MEDIUMTEXT")
  private String geometry;

  /** Westelijke rand van de rechthoek rond de straat. */
  @Column(name = "min_lon", nullable = false)
  private double minLon;

  /** Zuidelijke rand. */
  @Column(name = "min_lat", nullable = false)
  private double minLat;

  /** Oostelijke rand. */
  @Column(name = "max_lon", nullable = false)
  private double maxLon;

  /** Noordelijke rand. */
  @Column(name = "max_lat", nullable = false)
  private double maxLat;

  /** De id's van de wegen in OpenStreetMap waaruit de straat bestaat, gescheiden door komma's. */
  @Column(name = "osm_ids", nullable = false, columnDefinition = "TEXT")
  private String osmIds;
}
