package be.stepire.authservice.controller;

import be.stepire.authservice.dto.PlayerResponse;
import be.stepire.authservice.dto.PlayerUpdateRequest;
import be.stepire.authservice.dto.ReportRequest;
import be.stepire.authservice.service.PlayerService;
import be.stepire.authservice.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Het eigen profiel. Publiek via de gateway als {@code /players/me}.
 *
 * <p>Wie de speler is, komt uit de header {@code X-Player-Id}. Die header zet de gateway zelf,
 * nadat ze het token gecontroleerd heeft; een header die de app meestuurt, gooit de gateway weg. De
 * auth-service is daarom enkel via de gateway bereikbaar.
 */
@RestController
@RequestMapping("/api/players")
@RequiredArgsConstructor
public class PlayerController {

  /** Header waarin de gateway de sleutel van de ingelogde speler doorgeeft. */
  public static final String PLAYER_ID_HEADER = "X-Player-Id";

  private final PlayerService playerService;
  private final ReportService reportService;

  /**
   * Haalt het eigen profiel op.
   *
   * @param playerId sleutel van de ingelogde speler
   * @return 200 met het profiel
   */
  @GetMapping("/me")
  public PlayerResponse getMe(@RequestHeader(PLAYER_ID_HEADER) String playerId) {
    return playerService.getProfile(playerId);
  }

  /**
   * Past spelersnaam of kleur aan.
   *
   * @param playerId sleutel van de ingelogde speler
   * @param request de nieuwe waarden
   * @return 200 met het aangepaste profiel
   */
  @PutMapping("/me")
  public PlayerResponse updateMe(
      @RequestHeader(PLAYER_ID_HEADER) String playerId,
      @Valid @RequestBody PlayerUpdateRequest request) {
    return playerService.updateProfile(playerId, request);
  }

  /**
   * Verwijdert het eigen account.
   *
   * @param playerId sleutel van de ingelogde speler
   */
  @DeleteMapping("/me")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteMe(@RequestHeader(PLAYER_ID_HEADER) String playerId) {
    playerService.deleteAccount(playerId);
  }

  /**
   * Meldknop: een ongepaste spelersnaam melden.
   *
   * @param playerId de melder (van de gateway)
   * @param request de naam en de reden
   */
  @PostMapping("/report")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void report(
      @RequestHeader(PLAYER_ID_HEADER) String playerId, @Valid @RequestBody ReportRequest request) {
    reportService.report(playerId, request);
  }
}
