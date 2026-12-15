package be.stepire.scoreservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import be.stepire.scoreservice.config.ScoreRules;
import be.stepire.scoreservice.dto.PlayerSummary;
import be.stepire.scoreservice.dto.PushResult;
import be.stepire.scoreservice.mapper.NotificationMapper;
import be.stepire.scoreservice.model.GameEvent;
import be.stepire.scoreservice.model.GameEventType;
import be.stepire.scoreservice.model.PushDevice;
import be.stepire.scoreservice.repository.GameEventRepository;
import be.stepire.scoreservice.repository.PushDeviceRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests van het versturen van meldingen als push (stille uren, ongeldige tokens). */
@ExtendWith(MockitoExtension.class)
class PushJobUnitTest {

  /** 15 december 2026, 11 uur in België. */
  private static final Instant DAY = Instant.parse("2026-12-15T10:00:00Z");

  @Mock private FcmClient fcmClient;
  @Mock private GameEventRepository eventRepository;
  @Mock private PushDeviceRepository deviceRepository;
  @Mock private PlayerClient playerClient;

  private PushJob job(Instant now) {
    return new PushJob(
        fcmClient,
        eventRepository,
        deviceRepository,
        new NotificationMapper(),
        playerClient,
        ScoreRules.defaults(),
        Clock.fixed(now, ZoneOffset.UTC));
  }

  @Test
  void testStreetLostIsPushedToEveryPhoneAndInvalidTokensAreRemoved() {
    GameEvent lost =
        GameEvent.builder()
            .id(1L)
            .playerId("roel")
            .type(GameEventType.STREET_LOST)
            .streetName("Middenstraat")
            .otherPlayerId("tuur")
            .createdAt(DAY)
            .build();
    when(fcmClient.isEnabled()).thenReturn(true);
    when(eventRepository.findTop100ByPushedAtIsNullAndCreatedAtAfterOrderByIdAsc(any()))
        .thenReturn(List.of(lost));
    when(playerClient.lookup(List.of("tuur")))
        .thenReturn(Map.of("tuur", new PlayerSummary("tuur", "Tuur", "#5B6C9E")));
    when(deviceRepository.findByPlayerId("roel"))
        .thenReturn(List.of(device("gsm-1"), device("gsm-oud")));
    String text = "Tuur heeft de Middenstraat veroverd. Pak ze terug!";
    when(fcmClient.send("gsm-1", "Stepire", text)).thenReturn(PushResult.SENT);
    when(fcmClient.send("gsm-oud", "Stepire", text)).thenReturn(PushResult.INVALID_TOKEN);

    job(DAY).run();

    verify(deviceRepository).deleteByToken("gsm-oud");
    verify(deviceRepository, never()).deleteByToken("gsm-1");
    assertEquals(DAY, lost.getPushedAt());
    verify(eventRepository).save(lost);
  }

  @Test
  void testNothingHappensWithoutFirebaseOrAtNight() {
    job(DAY).run();
    verifyNoInteractions(eventRepository);

    when(fcmClient.isEnabled()).thenReturn(true);
    job(Instant.parse("2026-12-15T02:05:00Z")).run();
    verifyNoInteractions(eventRepository);
  }

  @Test
  void testQuietHoursInBelgium() {
    PushJob job = job(DAY);

    assertTrue(job.isQuiet(Instant.parse("2026-12-15T21:30:00Z")));
    assertTrue(job.isQuiet(Instant.parse("2026-12-15T06:59:00Z")));
    assertFalse(job.isQuiet(Instant.parse("2026-12-15T07:00:00Z")));
    assertFalse(job.isQuiet(Instant.parse("2026-12-15T20:59:00Z")));
  }

  private static PushDevice device(String token) {
    return PushDevice.builder().playerId("roel").token(token).lastSeenAt(DAY).build();
  }
}
