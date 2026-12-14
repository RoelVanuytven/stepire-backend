package be.stepire.authservice.controller;

import be.stepire.authservice.dto.PlayerLookupRequest;
import be.stepire.authservice.dto.PlayerSummaryResponse;
import be.stepire.authservice.service.PlayerService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Interne endpoints voor andere services. De gateway stuurt {@code /api/internal/**} nooit door:
 * van buitenaf is dit niet bereikbaar.
 */
@RestController
@RequestMapping("/api/internal/players")
@RequiredArgsConstructor
public class InternalPlayerController {

  private final PlayerService playerService;

  /**
   * Naam en kleur van spelers (voor de score-service, die de kaart kleurt).
   *
   * @param request de spelers
   * @return hun naam en kleur
   */
  @PostMapping("/lookup")
  public List<PlayerSummaryResponse> lookup(@Valid @RequestBody PlayerLookupRequest request) {
    return playerService.lookup(request.playerIds());
  }
}
