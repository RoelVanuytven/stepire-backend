package be.stepire.mapservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Het verhaal van een straat: naar wie of wat ze genoemd is. Tabel {@code street_story}.
 *
 * <p>De sleutel is {@code streetId} (en niet het interne id van {@link Street}): die blijft gelijk
 * als de straten opnieuw ingeladen worden, zodat een verhaal nooit verloren gaat.
 */
@Entity
@Table(name = "street_story")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StreetStory {

  /** Intern databank-id. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** De straat. */
  @Column(name = "street_id", nullable = false, unique = true, length = 200)
  private String streetId;

  /** Wikidata-id van de naamgever (bv. Q2183476), of null. */
  @Column(name = "wikidata_id", length = 20)
  private String wikidataId;

  /** Naar wie of wat de straat genoemd is (naam uit Wikidata of uit OpenStreetMap). */
  @Column(nullable = false, length = 200)
  private String title;

  /** Korte omschrijving, bv. "Vlaams dichter", of null. */
  @Column(length = 300)
  private String description;

  /** Inleiding van Wikipedia of de uitleg uit een voorstel, of null. */
  @Column(columnDefinition = "TEXT")
  private String text;

  /** Link naar het Wikipedia-artikel, of null. */
  @Column(name = "wikipedia_url", length = 500)
  private String wikipediaUrl;

  /** Waar het verhaal vandaan komt. */
  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private StorySource source;

  /** Wanneer Wikidata en Wikipedia het laatst gelezen werden. */
  @Column(name = "fetched_at", nullable = false)
  private Instant fetchedAt;
}
