package be.stepire.mapservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Een deelgemeente (bv. Olmen in Balen). Tabel {@code district}.
 *
 * <p>Heeft een gemeente in OpenStreetMap geen deelgemeenten, dan krijgt ze er één met haar eigen
 * naam, zodat elke straat altijd bij een deelgemeente hoort.
 */
@Entity
@Table(name = "district")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class District {

  /** Eigen sleutel: gemeente + naam, bv. {@code balen-olmen}. */
  @Id
  @Column(length = 100)
  private String id;

  /** De gemeente waartoe deze deelgemeente behoort. */
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "municipality_id", nullable = false)
  private Municipality municipality;

  /** Dezelfde kolom als {@link #municipality}, enkel om te lezen zonder de gemeente op te halen. */
  @Column(name = "municipality_id", insertable = false, updatable = false)
  private String municipalityId;

  /** Naam van de deelgemeente. */
  @Column(nullable = false, length = 80)
  private String name;
}
