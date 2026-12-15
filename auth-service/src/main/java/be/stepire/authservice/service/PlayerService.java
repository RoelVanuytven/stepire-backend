package be.stepire.authservice.service;

import be.stepire.authservice.dto.PlayerResponse;
import be.stepire.authservice.dto.PlayerSummaryResponse;
import be.stepire.authservice.dto.PlayerUpdateRequest;
import be.stepire.authservice.exception.PlayerAlreadyExistsException;
import be.stepire.authservice.exception.PlayerNotFoundException;
import be.stepire.authservice.mapper.PlayerMapper;
import be.stepire.authservice.model.Player;
import be.stepire.authservice.repository.PlayerReportRepository;
import be.stepire.authservice.repository.PlayerRepository;
import java.util.List;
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
  private final GameDataClient gameDataClient;
  private final PlayerReportRepository reportRepository;

  /**
   * Haalt het profiel van de ingelogde speler op.
   *
   * @param playerId sleutel van de speler uit het token
   * @return het profiel
   * @throws PlayerNotFoundException als het account niet meer bestaat
   */
  @Transactional(readOnly = true)
  public PlayerResponse getProfile(String playerId) {
    return playerMapper.toResponse(findPlayer(playerId), gameDataClient.totalsOf(playerId));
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
    return playerMapper.toResponse(
        playerRepository.save(player), gameDataClient.totalsOf(playerId));
  }

  /**
   * Verwijdert het account definitief, samen met de wandelingen en punten van de speler (in de
   * walk- en de score-service). Zijn straten gaan naar de volgende speler of worden weer vrij.
   *
   * @param playerId sleutel van de speler uit het token
   * @throws PlayerNotFoundException als het account niet meer bestaat
   */
  @Transactional
  public void deleteAccount(String playerId) {
    playerRepository.delete(findPlayer(playerId));
    reportRepository.deleteAllAbout(playerId);
    gameDataClient.deleteAllOf(playerId);
  }

  /**
   * Naam en kleur van spelers, voor andere services (de kaart toont de kleur van de eigenaar).
   *
   * @param playerIds de spelers
   * @return de gevonden spelers; onbekende ontbreken
   */
  @Transactional(readOnly = true)
  public List<PlayerSummaryResponse> lookup(List<String> playerIds) {
    return playerRepository.findByPlayerIdIn(playerIds).stream()
        .map(playerMapper::toSummary)
        .toList();
  }

  private Player findPlayer(String playerId) {
    return playerRepository.findByPlayerId(playerId).orElseThrow(PlayerNotFoundException::new);
  }
}
