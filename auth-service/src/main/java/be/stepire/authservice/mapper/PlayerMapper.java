package be.stepire.authservice.mapper;

import be.stepire.authservice.dto.AuthResponse;
import be.stepire.authservice.dto.PlayerResponse;
import be.stepire.authservice.model.Player;
import org.springframework.stereotype.Component;

/** Zet een {@link Player} om naar de DTO's voor de API. De entity zelf gaat nooit naar buiten. */
@Component
public class PlayerMapper {

  /**
   * Maakt het profiel voor de app.
   *
   * <p>Rijk en punten staan voorlopig op 0: die komen in fase 4 uit de score-service.
   *
   * @param player de speler uit de databank
   * @return het profiel zonder wachtwoord
   */
  public PlayerResponse toResponse(Player player) {
    return PlayerResponse.builder()
        .playerId(player.getPlayerId())
        .playerName(player.getPlayerName())
        .email(player.getEmail())
        .color(player.getColor())
        .empireMeters(0)
        .points(0)
        .build();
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
}
