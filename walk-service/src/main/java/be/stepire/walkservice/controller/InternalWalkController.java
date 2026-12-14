package be.stepire.walkservice.controller;

import be.stepire.walkservice.service.WalkService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Interne endpoints voor andere services. De gateway stuurt {@code /api/internal/**} nooit door:
 * enkel services in hetzelfde netwerk kunnen dit aanroepen.
 */
@RestController
@RequestMapping("/api/internal")
@RequiredArgsConstructor
public class InternalWalkController {

  private final WalkService walkService;

  /**
   * Wist alle wandelingen van een speler. De auth-service roept dit aan als een account verwijderd
   * wordt.
   *
   * @param playerId de speler
   */
  @DeleteMapping("/players/{playerId}/walks")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteAllOfPlayer(@PathVariable String playerId) {
    walkService.deleteAllOf(playerId);
  }
}
