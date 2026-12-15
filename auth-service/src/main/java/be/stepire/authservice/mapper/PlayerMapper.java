package be.stepire.authservice.mapper;

import be.stepire.authservice.dto.AuthResponse;
import be.stepire.authservice.dto.PlayerResponse;
import be.stepire.authservice.dto.PlayerSummaryResponse;
import be.stepire.authservice.dto.PlayerTotals;
import be.stepire.authservice.model.Player;
import java.util.List;
import org.springframework.stereotype.Component;

/** Zet een {@link Player} om naar de DTO's voor de API. De entity zelf gaat nooit naar buiten. */
@Component
public class PlayerMapper {

  /**
   * Maakt het profiel voor de app, zonder rijk en punten (bv. net na het registreren).
   *
   * @param player de speler uit de databank
   * @return het profiel zonder wachtwoord
   */
  public PlayerResponse toResponse(Player player) {
    return toResponse(player, PlayerTotals.NONE);
  }

  /**
   * Maakt het profiel voor de app, met rijk en punten uit de score-service.
   *
   * @param player de speler uit de databank
   * @param totals rijk en punten (null telt als 0)
   * @return het profiel zonder wachtwoord
   */
  public PlayerResponse toResponse(Player player, PlayerTotals totals) {
    PlayerTotals known = totals == null ? PlayerTotals.NONE : totals;
    return PlayerResponse.builder()
        .playerId(player.getPlayerId())
        .playerName(player.getPlayerName())
        .email(player.getEmail())
        .color(player.getColor())
        .empireMeters((int) known.empireMeters())
        .points((int) known.points())
        .empireByMunicipality(known.municipalities() == null ? List.of() : known.municipalities())
        .shield(known.shield())
        .build();
  }

  /**
   * Wat andere spelers van iemand mogen zien.
   *
   * @param player de speler
   * @return naam en kleur
   */
  public PlayerSummaryResponse toSummary(Player player) {
    return new PlayerSummaryResponse(
        player.getPlayerId(), player.getPlayerName(), player.getColor());
  }

  /**
   * Maakt het antwoord na registreren of inloggen.
   *
   * @param token het token voor de speler
   * @param player de speler uit de databank
   * @return token en profiel samen
   */
  public AuthResponse toAuthResponse(String token, Player player) {
    return new AuthResponse(token, toResponse(player));
  }

  /**
   * Maakt het antwoord na inloggen, met rijk en punten erbij.
   *
   * @param token het nieuwe token
   * @param player de speler
   * @param totals rijk en punten
   * @return token en profiel
   */
  public AuthResponse toAuthResponse(String token, Player player, PlayerTotals totals) {
    return new AuthResponse(token, toResponse(player, totals));
  }
}
