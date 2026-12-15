package be.stepire.groupservice.controller;

import be.stepire.groupservice.dto.GroupRequest;
import be.stepire.groupservice.dto.GroupResponse;
import be.stepire.groupservice.service.GroupQueryService;
import be.stepire.groupservice.service.GroupService;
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
 * Groepen voor de app. De gateway zet {@code /groups/**} om naar {@code /api/groups/**} en zet de
 * speler in de header {@code X-Player-Id}.
 */
@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
public class GroupController {

  private static final String PLAYER_HEADER = "X-Player-Id";

  private final GroupService groupService;
  private final GroupQueryService groupQueryService;

  /**
   * Groepen, op naam.
   *
   * @param playerId de speler
   * @param q deel van de naam (optioneel)
   * @param mine true = enkel de eigen groepen
   * @return de groepen
   */
  @GetMapping
  public List<GroupResponse> list(
      @RequestHeader(PLAYER_HEADER) String playerId,
      @RequestParam(required = false) String q,
      @RequestParam(defaultValue = "false") boolean mine) {
    return groupQueryService.list(playerId, q, mine);
  }

  /**
   * Een groep aanmaken.
   *
   * @param playerId de speler (wordt eigenaar)
   * @param request naam en uitleg
   * @return de nieuwe groep (201)
   */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public GroupResponse create(
      @RequestHeader(PLAYER_HEADER) String playerId, @Valid @RequestBody GroupRequest request) {
    return groupService.create(playerId, request);
  }

  /**
   * Eén groep met haar leden.
   *
   * @param playerId de speler
   * @param groupId de groep
   * @return de groep
   */
  @GetMapping("/{groupId}")
  public GroupResponse get(
      @RequestHeader(PLAYER_HEADER) String playerId, @PathVariable String groupId) {
    return groupQueryService.get(playerId, groupId);
  }

  /**
   * Een groep aanpassen (enkel de eigenaar).
   *
   * @param playerId de speler
   * @param groupId de groep
   * @param request nieuwe naam en uitleg
   * @return de aangepaste groep
   */
  @PutMapping("/{groupId}")
  public GroupResponse update(
      @RequestHeader(PLAYER_HEADER) String playerId,
      @PathVariable String groupId,
      @Valid @RequestBody GroupRequest request) {
    return groupService.update(playerId, groupId, request);
  }

  /**
   * Een groep verwijderen (enkel de eigenaar).
   *
   * @param playerId de speler
   * @param groupId de groep
   */
  @DeleteMapping("/{groupId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@RequestHeader(PLAYER_HEADER) String playerId, @PathVariable String groupId) {
    groupService.delete(playerId, groupId);
  }

  /**
   * Aansluiten bij een groep.
   *
   * @param playerId de speler
   * @param groupId de groep
   * @return de groep met de speler als lid
   */
  @PostMapping("/{groupId}/join")
  public GroupResponse join(
      @RequestHeader(PLAYER_HEADER) String playerId, @PathVariable String groupId) {
    return groupService.join(playerId, groupId);
  }

  /**
   * Een groep verlaten.
   *
   * @param playerId de speler
   * @param groupId de groep
   */
  @DeleteMapping("/{groupId}/members/me")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void leave(@RequestHeader(PLAYER_HEADER) String playerId, @PathVariable String groupId) {
    groupService.leave(playerId, groupId);
  }
}
