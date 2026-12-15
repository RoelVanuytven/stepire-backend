package be.stepire.scoreservice.controller;

import be.stepire.scoreservice.dto.MonthTotalsRequest;
import be.stepire.scoreservice.dto.OwnerResponse;
import be.stepire.scoreservice.dto.OwnersRequest;
import be.stepire.scoreservice.dto.PlayerMonthTotal;
import be.stepire.scoreservice.dto.PlayerTotalsResponse;
import be.stepire.scoreservice.dto.ScoreWalkRequest;
import be.stepire.scoreservice.dto.ScoreWalkResponse;
import be.stepire.scoreservice.dto.StoryDecisionRequest;
import be.stepire.scoreservice.service.MonthTotalsService;
import be.stepire.scoreservice.service.OwnerQueryService;
import be.stepire.scoreservice.service.PlayerScoreService;
import be.stepire.scoreservice.service.StoryEventService;
import be.stepire.scoreservice.service.WalkScoringService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Interne endpoints van de score-service, voor de walk-, map- en auth-service. De gateway stuurt
 * {@code /api/internal/**} nooit door.
 */
@RestController
@RequestMapping("/api/internal")
@RequiredArgsConstructor
public class InternalScoreController {

  private final WalkScoringService walkScoringService;
  private final OwnerQueryService ownerQueryService;
  private final PlayerScoreService playerScoreService;
  private final MonthTotalsService monthTotalsService;
  private final StoryEventService storyEventService;

  /**
   * Berekent de punten van een wandeling (walk-service).
   *
   * @param request de wandeling
   * @return de punten per straat
   */
  @PostMapping("/scores/walks")
  public ScoreWalkResponse scoreWalk(@Valid @RequestBody ScoreWalkRequest request) {
    return walkScoringService.score(request);
  }

  /**
   * De eigenaars van straten (map-service).
   *
   * @param request de straten
   * @return de eigenaars; vrije straten ontbreken
   */
  @PostMapping("/owners")
  public List<OwnerResponse> owners(@Valid @RequestBody OwnersRequest request) {
    return ownerQueryService.owners(request.streetIds());
  }

  /**
   * Rijk en punten van een speler (auth-service, voor het profiel).
   *
   * @param playerId de speler
   * @return zijn totalen
   */
  @GetMapping("/players/{playerId}/totals")
  public PlayerTotalsResponse totals(@PathVariable String playerId) {
    return ownerQueryService.totals(playerId);
  }

  /**
   * Wist alle punten van een speler (auth-service, account verwijderd).
   *
   * @param playerId de speler
   */
  @DeleteMapping("/players/{playerId}/scores")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteAllOfPlayer(@PathVariable String playerId) {
    playerScoreService.deleteAllOf(playerId);
  }

  /**
   * Punten deze maand en rijk van een lijst spelers (group-service, ranking van verenigingen).
   *
   * @param request spelers en maand
   * @return per speler zijn totalen
   */
  @PostMapping("/players/month-totals")
  public List<PlayerMonthTotal> monthTotals(@Valid @RequestBody MonthTotalsRequest request) {
    return monthTotalsService.totals(request);
  }

  /**
   * Welke van deze straten de speler al eens wandelde (map-service, lusplanner).
   *
   * @param playerId de speler
   * @param request de straten
   * @return de straten waar hij al punten haalde
   */
  @PostMapping("/players/{playerId}/known-streets")
  public List<String> knownStreets(
      @PathVariable String playerId, @Valid @RequestBody OwnersRequest request) {
    return ownerQueryService.knownStreets(playerId, request.streetIds());
  }

  /**
   * Een voorstel voor een straatverhaal is goed- of afgekeurd (map-service): melding en badge.
   *
   * @param playerId wie het voorstel deed
   * @param request de beslissing
   */
  @PostMapping("/players/{playerId}/story-decisions")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void storyDecided(
      @PathVariable String playerId, @Valid @RequestBody StoryDecisionRequest request) {
    storyEventService.decided(playerId, request);
  }
}
