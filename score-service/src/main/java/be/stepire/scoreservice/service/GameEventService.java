package be.stepire.scoreservice.service;

import be.stepire.scoreservice.model.GameEvent;
import be.stepire.scoreservice.model.GameEventType;
import be.stepire.scoreservice.repository.GameEventRepository;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Maakt meldingen aan voor spelers (straat kwijt, schild, schatkist …). */
@Service
@RequiredArgsConstructor
public class GameEventService {

  private final GameEventRepository eventRepository;
  private final Clock clock;

  /**
   * Bewaart een melding.
   *
   * @param playerId voor wie
   * @param type soort melding
   * @param streetId de straat, of null
   * @param streetName naam van de straat, of null
   * @param otherPlayerId de andere speler, of null
   * @param points punten erbij of eraf, of null
   */
  public void add(
      String playerId,
      GameEventType type,
      String streetId,
      String streetName,
      String otherPlayerId,
      Integer points) {
    eventRepository.save(
        GameEvent.builder()
            .playerId(playerId)
            .type(type)
            .streetId(streetId)
            .streetName(streetName)
            .otherPlayerId(otherPlayerId)
            .points(points)
            .createdAt(clock.instant())
            .read(false)
            .build());
  }

  /**
   * Bewaart een melding met extra uitleg.
   *
   * @param playerId voor wie
   * @param type soort melding
   * @param streetId de straat
   * @param streetName naam van de straat
   * @param points punten of vermenigvuldiger, of null
   * @param detail extra uitleg
   */
  public void addWithDetail(
      String playerId,
      GameEventType type,
      String streetId,
      String streetName,
      Integer points,
      String detail) {
    eventRepository.save(
        GameEvent.builder()
            .playerId(playerId)
            .type(type)
            .streetId(streetId)
            .streetName(streetName)
            .points(points)
            .detail(detail)
            .createdAt(clock.instant())
            .read(false)
            .build());
  }

  /**
   * Meldt aan de vorige eigenaar dat zijn straat veroverd is.
   *
   * @param loserId de vorige eigenaar
   * @param winnerId de nieuwe eigenaar
   * @param streetId de straat
   * @param streetName naam van de straat
   */
  public void streetLost(String loserId, String winnerId, String streetId, String streetName) {
    add(loserId, GameEventType.STREET_LOST, streetId, streetName, winnerId, null);
  }
}
