package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.NotificationListResponse;
import be.stepire.scoreservice.dto.NotificationResponse;
import be.stepire.scoreservice.dto.PlayerSummary;
import be.stepire.scoreservice.mapper.NotificationMapper;
import be.stepire.scoreservice.model.GameEvent;
import be.stepire.scoreservice.repository.GameEventRepository;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** De meldingen van een speler lezen en als gelezen markeren. */
@Service
@RequiredArgsConstructor
public class NotificationService {

  private final GameEventRepository eventRepository;
  private final PlayerClient playerClient;
  private final NotificationMapper notificationMapper;

  /**
   * De nieuwste 50 meldingen, met de namen van de andere spelers.
   *
   * @param playerId de speler
   * @return meldingen en aantal ongelezen
   */
  @Transactional(readOnly = true)
  public NotificationListResponse list(String playerId) {
    List<GameEvent> events =
        eventRepository.findTop50ByPlayerIdOrderByCreatedAtDescIdDesc(playerId);
    Map<String, PlayerSummary> players =
        playerClient.lookup(
            events.stream().map(GameEvent::getOtherPlayerId).filter(Objects::nonNull).toList());
    List<NotificationResponse> items =
        events.stream()
            .map(event -> {
              PlayerSummary other =
                  event.getOtherPlayerId() == null ? null : players.get(event.getOtherPlayerId());
              return notificationMapper.toResponse(
                  event, other == null ? null : other.playerName());
            })
            .toList();
    return new NotificationListResponse(
        eventRepository.countByPlayerIdAndReadFalse(playerId), items);
  }

  /**
   * Markeert alles als gelezen.
   *
   * @param playerId de speler
   */
  @Transactional
  public void markAllRead(String playerId) {
    eventRepository.markAllRead(playerId);
  }
}
