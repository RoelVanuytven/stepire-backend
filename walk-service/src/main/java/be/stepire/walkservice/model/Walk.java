package be.stepire.walkservice.model;

import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.geo.GeoJsonLineString;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexed;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Eén wandeling: een document in de collectie {@code walk} van MongoDB.
 *
 * <p>Waarom MongoDB? Een wandeling is één geheel (honderden tot duizenden punten) dat we altijd
 * samen lezen en schrijven. In één document past dat zonder extra tabel. Het veld {@code track}
 * heeft een 2dsphere-index, zodat we later kunnen zoeken welke wandelingen door een gebied liepen.
 */
@Document("walk")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Walk {

  /** Intern id van MongoDB; verlaat deze service nooit. */
  @Id private String id;

  /** Publieke sleutel van de wandeling (UUID). */
  @Indexed(unique = true)
  private String walkId;

  /** De speler (UUID uit de auth-service). */
  @Indexed private String playerId;

  /** Naam die de speler zelf kan aanpassen. */
  private String name;

  /** Vrije notitie van de speler. */
  private String note;

  /** Begin van de wandeling (UTC). */
  private Instant startedAt;

  /** Einde van de wandeling (UTC). */
  private Instant endedAt;

  /**
   * De ruwe GPS-punten, zoals de gsm ze doorgaf. Enkel nodig zolang de punten nog niet berekend
   * zijn: sinds 0.17.0 verdwijnen ze na het scoren (null) en blijft enkel het ingekorte spoor.
   */
  private List<GpsPointValue> points;

  /** Aantal ruwe GPS-punten vóór het inkorten (null zolang niet ingekort). */
  private Integer rawPointCount;

  /** Tijdstip waarop de ruwe punten weggegooid en het spoor ingekort is (UTC), of null. */
  private Instant compactedAt;

  /**
   * Het spoor als GeoJSON-lijn [lon, lat], zonder dubbele punten; null bij minder dan 2. Na het
   * scoren ingekort (Douglas-Peucker): een rechte straat houdt enkel begin en einde over.
   */
  @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE)
  private GeoJsonLineString track;

  /** Zijn de punten al berekend? */
  @Indexed private WalkStatus status;

  /** Afstand in meter die meetelt (na het wegfilteren door de score-service). */
  private int distanceMeters;

  /** Totaal aantal punten van deze wandeling. */
  private int totalPoints;

  /** Weerbonus: altijd NONE tot fase 5. */
  private String weatherBonus;

  /** De straten waarin de wandeling punten opleverde. */
  private List<WalkStreet> streets;

  /** Opbouw van de punten; null zolang de wandeling niet geteld is of van vóór 0.7.0. */
  private PointsBreakdownValue breakdown;

  /** Groepswandeling waaraan de speler deelnam, of null. */
  private String groupWalkId;

  /** Aantal aanwezigen bij de groepswandeling (de speler meegeteld), of null. */
  private Integer groupSize;

  /** De groepsbonus (1,2 tot 1,5), of null zonder groepsbonus. */
  private Double groupMultiplier;

  /** Tijdstip waarop de wandeling bewaard werd (UTC). */
  private Instant createdAt;
}
