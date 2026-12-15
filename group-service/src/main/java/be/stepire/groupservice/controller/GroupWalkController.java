package be.stepire.groupservice.controller;

import be.stepire.groupservice.dto.ClubRankingEntryResponse;
import be.stepire.groupservice.dto.GroupWalkResponse;
import be.stepire.groupservice.dto.JoinGroupWalkRequest;
import be.stepire.groupservice.dto.PingRequest;
import be.stepire.groupservice.service.ClubRankingService;
import be.stepire.groupservice.service.GroupWalkService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Groepswandelingen en de ranking van verenigingen. De gateway zet {@code /groups/**} en {@code
 * /group-walks/**} om naar {@code /api/...} en geeft de speler mee in {@code X-Player-Id}.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class GroupWalkController {

  private static final String PLAYER_ID = "X-Player-Id";

  private final GroupWalkService groupWalkService;
  private final ClubRankingService clubRankingService;

  /**
   * De ranking van de verenigingen.
   *
   * @param playerId de speler
   * @param type month (standaard) of empire
   * @return de groepen, de beste eerst
   */
  @GetMapping("/groups/rankings")
  public List<ClubRankingEntryResponse> rankings(
      @RequestHeader(PLAYER_ID) String playerId, @RequestParam(required = false) String type) {
    return clubRankingService.ranking(playerId, type);
  }

  /**
   * Start een groepswandeling (of geeft de lopende terug).
   *
   * @param playerId de speler (lid)
   * @param groupId de groep
   * @return de groepswandeling
   */
  @PostMapping("/groups/{groupId}/walks")
  @ResponseStatus(HttpStatus.CREATED)
  public GroupWalkResponse start(
      @RequestHeader(PLAYER_ID) String playerId, @PathVariable String groupId) {
    return groupWalkService.start(playerId, groupId);
  }

  /**
   * "Ik wandel mee" met de code.
   *
   * @param playerId de speler
   * @param request de code
   * @return de groepswandeling
   */
  @PostMapping("/group-walks/join")
  public GroupWalkResponse join(
      @RequestHeader(PLAYER_ID) String playerId, @Valid @RequestBody JoinGroupWalkRequest request) {
    return groupWalkService.join(playerId, request.code());
  }

  /**
   * Eén groepswandeling.
   *
   * @param playerId de speler
   * @param groupWalkId de groepswandeling
   * @return de groepswandeling
   */
  @GetMapping("/group-walks/{groupWalkId}")
  public GroupWalkResponse get(
      @RequestHeader(PLAYER_ID) String playerId, @PathVariable String groupWalkId) {
    return groupWalkService.get(playerId, groupWalkId);
  }

  /**
   * Je plaats van deze minuut.
   *
   * @param playerId de deelnemer
   * @param groupWalkId de groepswandeling
   * @param request de plaats
   */
  @PostMapping("/group-walks/{groupWalkId}/ping")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void ping(
      @RequestHeader(PLAYER_ID) String playerId,
      @PathVariable String groupWalkId,
      @Valid @RequestBody PingRequest request) {
    groupWalkService.ping(playerId, groupWalkId, request);
  }

  /**
   * Sluit de groepswandeling af (enkel wie ze startte).
   *
   * @param playerId de speler
   * @param groupWalkId de groepswandeling
   */
  @PostMapping("/group-walks/{groupWalkId}/end")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void end(@RequestHeader(PLAYER_ID) String playerId, @PathVariable String groupWalkId) {
    groupWalkService.end(playerId, groupWalkId);
  }
}
