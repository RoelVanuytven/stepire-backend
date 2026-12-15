package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.MapJubilee;
import be.stepire.scoreservice.dto.StoryDecisionRequest;
import be.stepire.scoreservice.model.GameEventType;
import be.stepire.scoreservice.repository.GameEventRepository;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Meldingen rond straatverhalen: een voorstel is goed- of afgekeurd (met de badge
 * Geschiedschrijver) en een straat in je gemeente is morgen 100, 150, 200 … jaar jarig.
 */
@Service
@RequiredArgsConstructor
public class StoryEventService {

  private final GameEventService gameEvents;
  private final GameEventRepository eventRepository;
  private final StreetScoreRepository scoreRepository;
  private final StatsRecorder statsRecorder;

  /**
   * Verwerkt een beslissing over een voorstel.
   *
   * @param playerId wie het voorstel deed
   * @param request de beslissing
   */
  @Transactional
  public void decided(String playerId, StoryDecisionRequest request) {
    gameEvents.add(
        playerId,
        request.approved() ? GameEventType.STORY_APPROVED : GameEventType.STORY_REJECTED,
        request.streetId(),
        request.streetName(),
        null,
        null);
    if (request.approved()) {
      statsRecorder.update(
          playerId,
          stats ->
              stats.setStoriesApproved(
                  (stats.getStoriesApproved() == null ? 0 : stats.getStoriesApproved()) + 1));
    }
  }

  /**
   * Meldt een jubileum van morgen aan iedereen die punten heeft in die gemeente. Wie al een melding
   * kreeg voor die straat sinds {@code since}, krijgt geen tweede.
   *
   * @param jubilee de straat
   * @param since begin van de dag waarop de taak draait
   * @return het aantal meldingen
   */
  @Transactional
  public int announce(MapJubilee jubilee, Instant since) {
    String detail = trim(jubileeText(jubilee), 300);
    int sent = 0;
    List<String> players = scoreRepository.findPlayerIdsInMunicipality(jubilee.municipalityId());
    for (String playerId : players) {
      if (eventRepository.existsByPlayerIdAndTypeAndStreetIdAndCreatedAtAfter(
          playerId, GameEventType.JUBILEE_TOMORROW, jubilee.streetId(), since)) {
        continue;
      }
      gameEvents.addWithDetail(
          playerId,
          GameEventType.JUBILEE_TOMORROW,
          jubilee.streetId(),
          jubilee.streetName(),
          jubilee.multiplier(),
          detail);
      sent++;
    }
    return sent;
  }

  /** "200 jaar geleden geboren: Pieter Coutereel". */
  static String jubileeText(MapJubilee jubilee) {
    String what =
        switch (jubilee.kind() == null ? "" : jubilee.kind()) {
          case "GEBOORTE" -> "geboren";
          case "STERFDAG" -> "gestorven";
          default -> "gebeurd";
        };
    String title = jubilee.title() == null ? jubilee.streetName() : jubilee.title();
    return jubilee.years() + " jaar geleden " + what + ": " + title;
  }

  private static String trim(String value, int max) {
    return value.length() <= max ? value : value.substring(0, max);
  }
}
