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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Een dag waarop een straat jarig is: geboorte, sterfdag, feestdag of gebeurtenis. Tabel {@code
 * story_date}. Een feestdag heeft geen jaar.
 */
@Entity
@Table(
    name = "story_date",
    indexes = {
      @Index(name = "idx_story_date_street", columnList = "street_id"),
      @Index(name = "idx_story_date_day", columnList = "date_month, date_day")
    })
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoryDate {

  /** Intern databank-id. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** De straat. */
  @Column(name = "street_id", nullable = false, length = 200)
  private String streetId;

  /** Soort datum. */
  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private StoryDateKind kind;

  /** Maand (1-12). */
  @Column(name = "date_month", nullable = false)
  private int month;

  /** Dag van de maand (1-31). */
  @Column(name = "date_day", nullable = false)
  private int day;

  /** Jaar, of null (feestdag). */
  @Column(name = "year_value")
  private Integer year;
}
