package be.stepire.scoreservice.service;

import be.stepire.scoreservice.config.ScoreRules;
import be.stepire.scoreservice.dto.PlayerSummary;
import be.stepire.scoreservice.dto.PushResult;
import be.stepire.scoreservice.mapper.NotificationMapper;
import be.stepire.scoreservice.model.GameEvent;
import be.stepire.scoreservice.model.PushDevice;
import be.stepire.scoreservice.repository.GameEventRepository;
import be.stepire.scoreservice.repository.PushDeviceRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Verstuurt de meldingen als push, om de 30 seconden (een "outbox": de melding staat al bewaard, de
 * push volgt). Niet tussen 22:00 en 08:00 in België: wat 's nachts gebeurt (1%-regel, schild,
 * jubileum) komt 's ochtends. Meldingen ouder dan 24 uur gaan niet meer als push.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PushJob {

  static final LocalTime QUIET_FROM = LocalTime.of(22, 0);
  static final LocalTime QUIET_UNTIL = LocalTime.of(8, 0);
  static final Duration MAX_AGE = Duration.ofHours(24);
  static final String TITLE = "Stepire";

  private final FcmClient fcmClient;
  private final GameEventRepository eventRepository;
  private final PushDeviceRepository deviceRepository;
  private final NotificationMapper notificationMapper;
  private final PlayerClient playerClient;
  private final ScoreRules rules;
  private final Clock clock;

  /** Eén ronde. */
  @Scheduled(
      initialDelayString = "${stepire.score.push.initial-delay:PT1M}",
      fixedDelayString = "${stepire.score.push.every:PT30S}")
  public void run() {
    Instant now = clock.instant();
    if (!fcmClient.isEnabled() || isQuiet(now)) {
      return;
    }
    eventRepository.skipOlderThan(now.minus(MAX_AGE), now);
    List<GameEvent> pending =
        eventRepository.findTop100ByPushedAtIsNullAndCreatedAtAfterOrderByIdAsc(now.minus(MAX_AGE));
    if (pending.isEmpty()) {
      return;
    }
    Map<String, PlayerSummary> others =
        playerClient.lookup(
            pending.stream().map(GameEvent::getOtherPlayerId).filter(Objects::nonNull).toList());
    int sent = 0;
    for (GameEvent event : pending) {
      sent += push(event, others);
      event.setPushedAt(now);
      eventRepository.save(event);
    }
    log.info("Push: {} meldingen, {} verstuurd", pending.size(), sent);
  }

  /** Stuurt één melding naar alle gsm's van de speler; geeft het aantal verstuurde. */
  private int push(GameEvent event, Map<String, PlayerSummary> others) {
    PlayerSummary other =
        event.getOtherPlayerId() == null ? null : others.get(event.getOtherPlayerId());
    String text =
        notificationMapper.toResponse(event, other == null ? null : other.playerName()).text();
    int sent = 0;
    for (PushDevice device : deviceRepository.findByPlayerId(event.getPlayerId())) {
      PushResult result = fcmClient.send(device.getToken(), TITLE, text);
      if (result == PushResult.SENT) {
        sent++;
      } else if (result == PushResult.INVALID_TOKEN) {
        deviceRepository.deleteByToken(device.getToken());
      }
    }
    return sent;
  }

  /** Stille uren in België (22:00 tot 08:00). */
  boolean isQuiet(Instant now) {
    LocalTime time = LocalTime.ofInstant(now, rules.zone());
    return !time.isBefore(QUIET_FROM) || time.isBefore(QUIET_UNTIL);
  }
}
