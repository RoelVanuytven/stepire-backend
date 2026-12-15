package be.stepire.scoreservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.scoreservice.dto.MapJubilee;
import be.stepire.scoreservice.dto.StoryDecisionRequest;
import be.stepire.scoreservice.model.GameEventType;
import be.stepire.scoreservice.model.PlayerStats;
import be.stepire.scoreservice.repository.GameEventRepository;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests: meldingen over voorstellen (met badge) en jubilea van morgen. */
@ExtendWith(MockitoExtension.class)
class StoryEventServiceUnitTest {

  private static final Instant SINCE = Instant.parse("2026-12-14T23:00:00Z");

  @Mock private GameEventService gameEvents;
  @Mock private GameEventRepository eventRepository;
  @Mock private StreetScoreRepository scoreRepository;
  @Mock private StatsRecorder statsRecorder;
  @InjectMocks private StoryEventService service;

  @Test
  @SuppressWarnings("unchecked")
  void testApprovedSuggestionGivesEventAndCountsForTheBadge() {
    service.decided("p", new StoryDecisionRequest("s1", "Kerkstraat", true));

    verify(gameEvents).add("p", GameEventType.STORY_APPROVED, "s1", "Kerkstraat", null, null);
    ArgumentCaptor<Consumer<PlayerStats>> change = ArgumentCaptor.forClass(Consumer.class);
    verify(statsRecorder).update(eq("p"), change.capture());
    PlayerStats stats = PlayerStats.builder().playerId("p").build();
    change.getValue().accept(stats);
    change.getValue().accept(stats);
    assertEquals(2, stats.getStoriesApproved());
  }

  @Test
  void testRejectedSuggestionGivesOnlyAnEvent() {
    service.decided("p", new StoryDecisionRequest("s1", "Kerkstraat", false));

    verify(gameEvents).add("p", GameEventType.STORY_REJECTED, "s1", "Kerkstraat", null, null);
    verify(statsRecorder, never()).update(any(), any());
  }

  @Test
  void testJubileeIsAnnouncedOncePerPlayerInTheMunicipality() {
    MapJubilee jubilee =
        new MapJubilee("s1", "Coutereelstraat", "balen", "Pieter Coutereel", "GEBOORTE", 200, 5);
    when(scoreRepository.findPlayerIdsInMunicipality("balen")).thenReturn(List.of("a", "b"));
    when(eventRepository.existsByPlayerIdAndTypeAndStreetIdAndCreatedAtAfter(
            "a", GameEventType.JUBILEE_TOMORROW, "s1", SINCE))
        .thenReturn(true);

    int sent = service.announce(jubilee, SINCE);

    assertEquals(1, sent);
    verify(gameEvents)
        .addWithDetail(
            "b",
            GameEventType.JUBILEE_TOMORROW,
            "s1",
            "Coutereelstraat",
            5,
            "200 jaar geleden geboren: Pieter Coutereel");
  }

  @Test
  void testJubileeTextPerKind() {
    assertEquals(
        "150 jaar geleden gestorven: X",
        StoryEventService.jubileeText(new MapJubilee("s", "Straat", "m", "X", "STERFDAG", 150, 5)));
    assertEquals(
        "200 jaar geleden gebeurd: Straat",
        StoryEventService.jubileeText(
            new MapJubilee("s", "Straat", "m", null, "GEBEURTENIS", 200, 5)));
  }
}
