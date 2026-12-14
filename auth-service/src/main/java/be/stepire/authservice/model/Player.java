package be.stepire.authservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * Een speler met een account. Tabel {@code player} in de databank van de auth-service.
 *
 * <p>Andere services kennen een speler enkel via {@code playerId} (een UUID), nooit via het
 * databank-id: zo blijven de services los van elkaar.
 */
@Entity
@Table(name = "player")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Player {

  /** Intern databank-id; verlaat deze service nooit. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Publieke, unieke sleutel van de speler (UUID). Staat ook in het token. */
  @Column(name = "player_id", nullable = false, unique = true, updatable = false, length = 36)
  private String playerId;

  /** Naam die andere spelers zien. Uniek. */
  @Column(name = "player_name", nullable = false, unique = true, length = 20)
  private String playerName;

  /** E-mailadres om in te loggen, altijd in kleine letters. Uniek. */
  @Column(nullable = false, unique = true, length = 254)
  private String email;

  /** BCrypt-hash van het wachtwoord. Het wachtwoord zelf bewaren we nooit. */
  @Column(name = "password_hash", nullable = false, length = 72)
  private String passwordHash;

  /** Kleur van de speler op de kaart, als #RRGGBB. */
  @Column(nullable = false, length = 7)
  private String color;

  /** Antwoord op de vraag "Ben je 13 jaar of ouder?". */
  @Column(name = "is_thirteen_or_older", nullable = false)
  private boolean thirteenOrOlder;

  /** E-mailadres van een ouder; enkel ingevuld bij spelers jonger dan 13. */
  @Column(name = "parent_email", length = 254)
  private String parentEmail;

  /** Tijdstip waarop het account gemaakt is (UTC). */
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;
}
