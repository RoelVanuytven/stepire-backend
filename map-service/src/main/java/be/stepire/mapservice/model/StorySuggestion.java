package be.stepire.mapservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Een voorstel van een speler: naar wie of wat een straat genoemd is. Tabel {@code
 * story_suggestion}. Een beheerder keurt het goed of af.
 */
@Entity
@Table(
    name = "story_suggestion",
    indexes = @Index(name = "idx_story_suggestion_status", columnList = "status, created_at"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StorySuggestion {

  /** Intern databank-id, ook de sleutel voor de beheerder. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** De straat. */
  @Column(name = "street_id", nullable = false, length = 200)
  private String streetId;

  /** Wie het voorstel deed. */
  @Column(name = "player_id", nullable = false, length = 36)
  private String playerId;

  /** Naar wie of wat de straat genoemd is, volgens de speler. */
  @Column(name = "named_after", nullable = false, length = 120)
  private String namedAfter;

  /** Wikidata-id, of null. */
  @Column(name = "wikidata_id", length = 20)
  private String wikidataId;

  /** Uitleg van de speler, of null. */
  @Column(length = 500)
  private String note;

  /** Stand. */
  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private SuggestionStatus status;

  /** Wanneer het voorstel kwam. */
  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  /** Wanneer de beheerder besliste, of null. */
  @Column(name = "decided_at")
  private Instant decidedAt;
}
