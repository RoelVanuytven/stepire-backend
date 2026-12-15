package be.stepire.groupservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * Een groep spelers die samen wandelen, bv. "Chiro zondagwandeling". Tabel {@code walk_group}
 * ({@code group} is een gereserveerd woord in SQL).
 *
 * <p>{@code ownerId} verwijst naar een speler in de auth-service. Er is geen foreign key: elke
 * service bezit haar eigen gegevens.
 */
@Entity
@Table(
    name = "walk_group",
    indexes = @Index(name = "idx_walk_group_owner", columnList = "owner_id"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WalkGroup {

  /** Intern databank-id; verlaat deze service nooit. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Publieke sleutel (UUID). */
  @Column(name = "group_id", nullable = false, unique = true, length = 36)
  private String groupId;

  /**
   * Naam van de groep. Uniek; MySQL vergelijkt standaard zonder hoofdletters en accenten, dus
   * "Chiro" en "chiro" kunnen niet allebei bestaan.
   */
  @Column(nullable = false, unique = true, length = 40)
  private String name;

  /** Korte uitleg, of null. */
  @Column(length = 300)
  private String description;

  /** De speler die de groep aanmaakte; enkel hij mag ze aanpassen of verwijderen. */
  @Column(name = "owner_id", nullable = false, length = 36)
  private String ownerId;

  /** Wanneer de groep aangemaakt werd. */
  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
