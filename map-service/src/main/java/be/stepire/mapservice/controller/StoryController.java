package be.stepire.mapservice.controller;

import be.stepire.mapservice.dto.StorySuggestionRequest;
import be.stepire.mapservice.dto.StorySuggestionResponse;
import be.stepire.mapservice.dto.StreetStoryResponse;
import be.stepire.mapservice.service.StoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Straatverhalen. Via de gateway bereikbaar als {@code /map/streets/{streetId}/story} en {@code
 * /map/streets/{streetId}/story-suggestions}.
 */
@RestController
@RequestMapping("/api/map/streets/{streetId}")
@RequiredArgsConstructor
public class StoryController {

  private final StoryService storyService;

  /**
   * Het verhaal van een straat.
   *
   * @param playerId de speler (van de gateway)
   * @param streetId de straat
   * @return het verhaal, op slot of niet
   */
  @GetMapping("/story")
  public StreetStoryResponse getStory(
      @RequestHeader("X-Player-Id") String playerId, @PathVariable String streetId) {
    return storyService.getStory(playerId, streetId);
  }

  /**
   * Een voorstel: naar wie of wat is de straat genoemd?
   *
   * @param playerId de speler (van de gateway)
   * @param streetId de straat
   * @param request het voorstel
   * @return het bewaarde voorstel (201)
   */
  @PostMapping("/story-suggestions")
  @ResponseStatus(HttpStatus.CREATED)
  public StorySuggestionResponse suggest(
      @RequestHeader("X-Player-Id") String playerId,
      @PathVariable String streetId,
      @Valid @RequestBody StorySuggestionRequest request) {
    return storyService.suggest(playerId, streetId, request);
  }
}
