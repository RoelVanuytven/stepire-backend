package be.stepire.scoreservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.scoreservice.config.DailyRules;
import be.stepire.scoreservice.dto.RankingsChangedEvent;
import be.stepire.scoreservice.dto.ShieldStatus;
import be.stepire.scoreservice.model.GameEventType;
import be.stepire.scoreservice.model.PlayerShield;
import be.stepire.scoreservice.model.StreetScore;
import be.stepire.scoreservice.repository.PlayerShieldRepository;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

/** Unit tests: de 1%-regel en het schild. */
@ExtendWith(MockitoExtension.class)
class DailyRulesServiceUnitTest {

  private static final String A = "speler-a";
  private static final String B = "speler-b";
  private static final LocalDate DAY = LocalDate.of(2026, 12, 14);

  @Mock private StreetScoreRepository scoreRepository;
  @Mock private PlayerShieldRepository shieldRepository;
  @Mock private ActivityRecorder activityRecorder;
  @Mock private OwnershipService ownershipService;
  @Mock private GameEventService gameEvents;
  @Mock private ApplicationEventPublisher events;
  @Mock private StatsRecorder statsRecorder;

  private DailyRulesService service;

  @BeforeEach
  void setUp() {
    service =
        new DailyRulesService(
            scoreRepository,
            shieldRepository,
            activityRecorder,
            ownershipService,
            gameEvents,
            DailyRules.defaults(),
            Clock.fixed(Instant.parse("2026-12-15T02:05:00Z"), ZoneOffset.UTC),
            events,
            statsRecorder);
  }

  private PlayerShield saved() {
    ArgumentCaptor<PlayerShield> captor = ArgumentCaptor.forClass(PlayerShield.class);
    verify(shieldRepository).save(captor.capture());
    return captor.getValue();
  }

  private static StreetScore score(String street, int points) {
    return StreetScore.builder()
        .playerId(A)
        .streetId(street)
        .streetName("Kerkstraat")
        .districtId("dorp-centrum")
        .municipalityId("dorp")
        .lengthMeters(202)
        .points(points)
        .build();
  }

  @Test
  void testActiveDayAddsToTheStreakAndTheSeventhGivesAShield() {
    when(shieldRepository.findById(A))
        .thenReturn(Optional.of(new PlayerShield(A, 6, false, DAY.minusDays(1))));
    when(activityRecorder.metersOn(A, DAY)).thenReturn(800);

    service.processPlayer(A, DAY);

    PlayerShield shield = saved();
    assertEquals(7, shield.getStreakDays());
    assertTrue(shield.isHasShield());
    assertEquals(DAY, shield.getCheckedDay());
    verify(gameEvents).add(A, GameEventType.SHIELD_EARNED, null, null, null, null);
  }

  @Test
  void testInactiveDayWithAShieldUsesTheShieldAndKeepsThePoints() {
    when(shieldRepository.findById(A))
        .thenReturn(Optional.of(new PlayerShield(A, 9, true, DAY.minusDays(1))));
    when(activityRecorder.metersOn(A, DAY)).thenReturn(300);

    service.processPlayer(A, DAY);

    PlayerShield shield = saved();
    assertFalse(shield.isHasShield());
    assertEquals(0, shield.getStreakDays());
    verify(gameEvents).add(A, GameEventType.SHIELD_USED, null, null, null, null);
    verify(scoreRepository, never()).findByPlayerId(any());
  }

  @Test
  void testInactiveDayWithoutShieldTakesOnePercentAtLeastOnePoint() {
    StreetScore big = score("dorp-kerkstraat", 250);
    StreetScore small = score("dorp-molenweg", 40);
    when(shieldRepository.findById(A)).thenReturn(Optional.empty());
    when(activityRecorder.metersOn(A, DAY)).thenReturn(0);
    when(scoreRepository.findByPlayerId(A)).thenReturn(List.of(big, small));
    when(ownershipService.ownerOf("dorp-kerkstraat")).thenReturn(Optional.of(A));
    when(ownershipService.ownerOf("dorp-molenweg")).thenReturn(Optional.of(A));
    when(ownershipService.recompute(any(), any()))
        .thenReturn(Optional.of(A))
        .thenReturn(Optional.of(B));

    service.processPlayer(A, DAY);

    assertEquals(248, big.getPoints());
    assertEquals(39, small.getPoints());
    verify(gameEvents).add(A, GameEventType.STREETS_DECAYED, null, null, null, -3);
    verify(gameEvents).streetLost(A, B, "dorp-molenweg", "Kerkstraat");
    verify(events).publishEvent(any(RankingsChangedEvent.class));
  }

  @Test
  void testADayIsNeverProcessedTwice() {
    when(shieldRepository.findById(A)).thenReturn(Optional.of(new PlayerShield(A, 2, false, DAY)));

    service.processPlayer(A, DAY);

    verify(shieldRepository, never()).save(any());
    verify(activityRecorder, never()).metersOn(any(), any());
  }

  @Test
  void testStatusCountsTheDaysToTheNextShield() {
    when(shieldRepository.findById(A)).thenReturn(Optional.of(new PlayerShield(A, 4, false, DAY)));
    when(shieldRepository.findById(B)).thenReturn(Optional.of(new PlayerShield(B, 8, true, DAY)));

    assertEquals(new ShieldStatus(false, 4, 3), service.status(A));
    assertEquals(new ShieldStatus(true, 8, 0), service.status(B));
    assertEquals(new ShieldStatus(false, 0, 7), service.status("nieuw"));
  }
}
