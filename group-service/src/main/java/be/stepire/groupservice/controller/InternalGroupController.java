package be.stepire.groupservice.controller;

import be.stepire.groupservice.dto.PresenceResponse;
import be.stepire.groupservice.service.GroupService;
import be.stepire.groupservice.service.GroupWalkService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Interne endpoints voor de auth- en walk-service. De gateway stuurt {@code /api/internal/**} nooit
 * door.
 */
@RestController
@RequestMapping("/api/internal")
@RequiredArgsConstructor
public class InternalGroupController {

  private final GroupService groupService;
  private final GroupWalkService groupWalkService;

  /**
   * Wist de groepen en lidmaatschappen van een speler (zijn account is verwijderd).
   *
   * @param playerId de speler
   */
  @DeleteMapping("/players/{playerId}/groups")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteAllOfPlayer(@PathVariable String playerId) {
    groupService.deleteAllOf(playerId);
  }

  /**
   * Aanwezigheid en groepsbonus van een speler bij een groepswandeling (walk-service).
   *
   * @param groupWalkId de groepswandeling
   * @param playerId de speler
   * @return aantal aanwezigen en de bonus
   */
  @GetMapping("/group-walks/{groupWalkId}/presence")
  public PresenceResponse presence(
      @PathVariable String groupWalkId, @RequestParam String playerId) {
    return groupWalkService.presence(groupWalkId, playerId);
  }
}
