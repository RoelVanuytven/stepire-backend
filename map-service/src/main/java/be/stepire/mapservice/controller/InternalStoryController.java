package be.stepire.mapservice.controller;

import be.stepire.mapservice.dto.JubileeResponse;
import be.stepire.mapservice.dto.PendingSuggestionResponse;
import be.stepire.mapservice.service.StoryJubileeService;
import be.stepire.mapservice.service.StoryService;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Interne endpoints voor straatverhalen: de jubilea (voor de score-service) en het goed- of
 * afkeuren van voorstellen (voor de beheerder, met {@code deploy/story-suggestions.py} op de
 * server). De gateway stuurt {@code /api/internal/**} nooit door.
 */
@RestController
@RequestMapping("/api/internal")
@RequiredArgsConstructor
public class InternalStoryController {

  private final StoryService storyService;
  private final StoryJubileeService jubileeService;

  /**
   * Straten met een rond jubileum op een dag.
   *
   * @param date de dag (jjjj-mm-dd)
   * @return de straten
   */
  @GetMapping("/stories/jubilees")
  public List<JubileeResponse> getJubilees(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
    return jubileeService.jubilees(date);
  }

  /**
   * De voorstellen die wachten.
   *
   * @return de voorstellen, de oudste eerst
   */
  @GetMapping("/story-suggestions")
  public List<PendingSuggestionResponse> getPending() {
    return storyService.pending();
  }

  /**
   * Keurt een voorstel goed.
   *
   * @param suggestionId het voorstel
   * @return 204
   */
  @PostMapping("/story-suggestions/{suggestionId}/approve")
  public ResponseEntity<Void> approve(@PathVariable long suggestionId) {
    storyService.decide(suggestionId, true);
    return ResponseEntity.noContent().build();
  }

  /**
   * Wist de voorstellen van een speler (auth-service, account verwijderd).
   *
   * @param playerId de speler
   * @return 204
   */
  @DeleteMapping("/players/{playerId}/story-suggestions")
  public ResponseEntity<Void> deleteSuggestionsOf(@PathVariable String playerId) {
    storyService.deleteSuggestionsOf(playerId);
    return ResponseEntity.noContent().build();
  }

  /**
   * Keurt een voorstel af.
   *
   * @param suggestionId het voorstel
   * @return 204
   */
  @PostMapping("/story-suggestions/{suggestionId}/reject")
  public ResponseEntity<Void> reject(@PathVariable long suggestionId) {
    storyService.decide(suggestionId, false);
    return ResponseEntity.noContent().build();
  }
}
