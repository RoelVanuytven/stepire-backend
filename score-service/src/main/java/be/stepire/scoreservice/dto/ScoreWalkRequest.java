package be.stepire.scoreservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * Een wandeling om punten voor te berekenen (van de walk-service).
 *
 * @param walkId sleutel van de wandeling
 * @param playerId de speler
 * @param startedAt begin; bepaalt de dag voor "hoogstens 2 doortochten per dag"
 * @param endedAt einde; tijdstip van de punten (bij een gelijke stand wint wie eerst was)
 * @param points de ruwe GPS-punten
 * @param weatherBonus NONE, RAIN of FROST (van de weather-service); ontbreekt = NONE
 * @param groupMultiplier groepsbonus (1,2 / 1,35 / 1,5); ontbreekt = geen groepswandeling
 */
public record ScoreWalkRequest(
    @NotBlank String walkId,
    @NotBlank String playerId,
    @NotNull Instant startedAt,
    @NotNull Instant endedAt,
    @NotNull List<@Valid @NotNull GpsPoint> points,
    String weatherBonus,
    Double groupMultiplier) {

  /**
   * Een wandeling zonder groepsbonus.
   *
   * @param walkId sleutel van de wandeling
   * @param playerId de speler
   * @param startedAt begin
   * @param endedAt einde
   * @param points de ruwe GPS-punten
   * @param weatherBonus NONE, RAIN of FROST
   */
  public ScoreWalkRequest(
      String walkId,
      String playerId,
      Instant startedAt,
      Instant endedAt,
      List<GpsPoint> points,
      String weatherBonus) {
    this(walkId, playerId, startedAt, endedAt, points, weatherBonus, null);
  }

  /**
   * De groepsbonus, 1 zonder groepswandeling.
   *
   * @return de vermenigvuldiging
   */
  public double groupMultiplierOrOne() {
    return groupMultiplier == null || groupMultiplier < 1 ? 1.0 : groupMultiplier;
  }
}
