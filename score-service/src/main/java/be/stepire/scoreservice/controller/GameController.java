package be.stepire.scoreservice.controller;

import be.stepire.scoreservice.dto.BadgeResponse;
import be.stepire.scoreservice.dto.NotificationListResponse;
import be.stepire.scoreservice.dto.TreasureResponse;
import be.stepire.scoreservice.service.BadgeService;
import be.stepire.scoreservice.service.NotificationService;
import be.stepire.scoreservice.service.TreasureService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Meldingen, schatkist en badges voor de app. De gateway zet {@code /notifications/**}, {@code
 * /treasure} en {@code /badges} om naar {@code /api/...} en geeft de speler mee in {@code
 * X-Player-Id}.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class GameController {

  private final NotificationService notificationService;
  private final TreasureService treasureService;
  private final BadgeService badgeService;

  /**
   * Jouw meldingen, nieuwste eerst.
   *
   * @param playerId de speler (van de gateway)
   * @return meldingen en aantal ongelezen
   */
  @GetMapping("/notifications")
  public NotificationListResponse notifications(@RequestHeader("X-Player-Id") String playerId) {
    return notificationService.list(playerId);
  }

  /**
   * Alles als gelezen markeren.
   *
   * @param playerId de speler (van de gateway)
   */
  @PostMapping("/notifications/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void markRead(@RequestHeader("X-Player-Id") String playerId) {
    notificationService.markAllRead(playerId);
  }

  /**
   * De schatkist van vandaag.
   *
   * @param playerId de speler (van de gateway)
   * @param lat breedtegraad van de speler
   * @param lon lengtegraad van de speler
   * @return 200 met de kist, of 204 als er geen nieuwe straat in de buurt ligt
   */
  @GetMapping("/treasure")
  public ResponseEntity<TreasureResponse> treasure(
      @RequestHeader("X-Player-Id") String playerId,
      @RequestParam(required = false) Double lat,
      @RequestParam(required = false) Double lon) {
    return treasureService
        .today(playerId, lat, lon)
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.noContent().build());
  }

  /**
   * Je badges, behaald of niet.
   *
   * @param playerId de speler (van de gateway)
   * @return de badges
   */
  @GetMapping("/badges")
  public List<BadgeResponse> badges(@RequestHeader("X-Player-Id") String playerId) {
    return badgeService.badges(playerId);
  }
}
