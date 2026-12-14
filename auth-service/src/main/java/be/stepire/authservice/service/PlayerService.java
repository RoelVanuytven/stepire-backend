package be.stepire.authservice.service;

import be.stepire.authservice.dto.PlayerResponse;
import be.stepire.authservice.dto.PlayerUpdateRequest;
import be.stepire.authservice.exception.PlayerAlreadyExistsException;
import be.stepire.authservice.exception.PlayerNotFoundException;
import be.stepire.authservice.mapper.PlayerMapper;
import be.stepire.authservice.model.Player;
import be.stepire.authservice.repository.PlayerRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Het eigen profiel: ophalen, aanpassen en het account verwijderen. */
@Service
@RequiredArgsConstructor
public class PlayerService {

  private final PlayerRepository playerRepository;
  private final PlayerMapper playerMapper;
  private final PlayerNameValidator playerNameValidator;

  /**
   * Haalt het profiel van de ingelogde speler op.
   *
   * @param playerId sleutel van de speler uit het token
   * @return het profiel
   * @throws PlayerNotFoundException als het account niet meer bestaat
   */
  @Transactional(readOnly = true)
  public PlayerResponse getProfile(String playerId) {
    return playerMapper.toResponse(findPlayer(playerId));
  }

  /**
   * Past spelersnaam en/of kleur aan. Velden die niet meegestuurd zijn, blijven ongewijzigd.
   *
   * @param playerId sleutel van de speler uit het token
   * @param request de nieuwe waarden
   * @return het aangepaste profiel
   * @throws PlayerAlreadyExistsException als de nieuwe naam al van iemand anders is
   */
  @Transactional
  public PlayerResponse updateProfile(String playerId, PlayerUpdateRequest request) {
    Player player = findPlayer(playerId);

    if (request.playerName() != null) {
      String newName = request.playerName().trim();
      boolean isOtherName = !newName.equalsIgnoreCase(player.getPlayerName());
      playerNameValidator.validate(newName);
      if (isOtherName && playerRepository.existsByPlayerNameIgnoreCase(newName)) {
        throw new PlayerAlreadyExistsException("Deze spelersnaam is al in gebruik");
      }
      player.setPlayerName(newName);
    }
    if (request.color() != null) {
      player.setColor(request.color().toUpperCase(Locale.ROOT));
    }
    return playerMapper.toResponse(playerRepository.save(player));
  }

  /**
   * Verwijdert het account definitief uit de databank.
   *
   * @param playerId sleutel van de speler uit het token
   * @throws PlayerNotFoundException als het account niet meer bestaat
   */
  @Transactional
  public void deleteAccount(String playerId) {
    playerRepository.delete(findPlayer(playerId));
  }

  private Player findPlayer(String playerId) {
    return playerRepository.findByPlayerId(playerId).orElseThrow(PlayerNotFoundException::new);
  }
}
