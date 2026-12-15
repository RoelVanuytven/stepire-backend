package be.stepire.mapservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Welke gemeente een stuk weg van OpenStreetMap opgeëist heeft. Tabel {@code street_way}.
 *
 * <p>Een weg op de grens komt in het antwoord van Overpass van beide gemeenten voor. De sleutel is
 * de OSM-id: zo kan elke weg maar bij één gemeente horen (vangnet tegen dubbele straten zoals
 * Wezelhof in Balen én Mol). Wordt een gemeente opnieuw ingeladen, dan worden haar rijen vervangen.
 */
@Entity
@Table(
    name = "street_way",
    indexes = @Index(name = "idx_street_way_municipality", columnList = "municipality_id"))
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class StreetWay {

  /** Id van de weg in OpenStreetMap. */
  @Id
  @Column(name = "osm_id")
  private Long osmId;

  /** De gemeente die de weg heeft. */
  @Column(name = "municipality_id", nullable = false, length = 40)
  private String municipalityId;
}
