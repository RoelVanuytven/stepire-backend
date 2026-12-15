package be.stepire.groupservice.controller;

import be.stepire.groupservice.service.GroupService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Interne endpoints voor de auth-service. De gateway stuurt {@code /api/internal/**} nooit door.
 */
@RestController
@RequestMapping("/api/internal")
@RequiredArgsConstructor
public class InternalGroupController {

  private final GroupService groupService;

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
}
