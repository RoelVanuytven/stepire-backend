package be.stepire.walkservice.controller;

import be.stepire.walkservice.dto.WalkRequest;
import be.stepire.walkservice.dto.WalkResponse;
import be.stepire.walkservice.dto.WalkUpdateRequest;
import be.stepire.walkservice.service.WalkService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints van de eigen wandelingen. Via de gateway bereikbaar als {@code /walks/**}; de gateway
 * zet de speler in de header {@code X-Player-Id}.
 */
@RestController
@RequestMapping("/api/walks")
@RequiredArgsConstructor
public class WalkController {

  private static final String PLAYER_HEADER = "X-Player-Id";

  private final WalkService walkService;

  /**
   * Bewaart een wandeling en berekent de punten.
   *
   * @param playerId de speler
   * @param request de wandeling
   * @return de bewaarde wandeling
   */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public WalkResponse create(
      @RequestHeader(PLAYER_HEADER) String playerId, @Valid @RequestBody WalkRequest request) {
    return walkService.create(playerId, request);
  }

  /**
   * De eigen wandelingen.
   *
   * @param playerId de speler
   * @param q zoektekst (naam)
   * @param sort date of points
   * @return de wandelingen
   */
  @GetMapping
  public List<WalkResponse> list(
      @RequestHeader(PLAYER_HEADER) String playerId,
      @RequestParam(required = false) String q,
      @RequestParam(defaultValue = "date") String sort) {
    return walkService.list(playerId, q, sort);
  }

  /**
   * Eén eigen wandeling.
   *
   * @param playerId de speler
   * @param walkId sleutel
   * @return de wandeling
   */
  @GetMapping("/{walkId}")
  public WalkResponse get(
      @RequestHeader(PLAYER_HEADER) String playerId, @PathVariable String walkId) {
    return walkService.get(playerId, walkId);
  }

  /**
   * Naam en notitie aanpassen.
   *
   * @param playerId de speler
   * @param walkId sleutel
   * @param request nieuwe naam en notitie
   * @return de aangepaste wandeling
   */
  @PutMapping("/{walkId}")
  public WalkResponse update(
      @RequestHeader(PLAYER_HEADER) String playerId,
      @PathVariable String walkId,
      @Valid @RequestBody WalkUpdateRequest request) {
    return walkService.update(playerId, walkId, request);
  }

  /**
   * Eigen wandeling verwijderen.
   *
   * @param playerId de speler
   * @param walkId sleutel
   */
  @DeleteMapping("/{walkId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@RequestHeader(PLAYER_HEADER) String playerId, @PathVariable String walkId) {
    walkService.delete(playerId, walkId);
  }
}
