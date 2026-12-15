package be.stepire.walkservice.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import be.stepire.walkservice.config.WalkProperties;
import be.stepire.walkservice.model.Walk;
import be.stepire.walkservice.model.WalkStatus;
import be.stepire.walkservice.repository.WalkRepository;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests van de geplande taak die wandelingen zonder punten opnieuw probeert. */
class PendingWalkScorerUnitTest {

  private final WalkRepository repository = mock(WalkRepository.class);
  private final WalkScorer scorer = mock(WalkScorer.class);
  private final Walk first = Walk.builder().walkId("w1").build();
  private final Walk second = Walk.builder().walkId("w2").build();

  @Test
  void testScoredPendingWalksAreSaved() {
    when(repository.findByStatus(WalkStatus.PENDING)).thenReturn(List.of(first, second));
    when(scorer.attempt(any())).thenReturn(ScoreAttempt.SCORED);

    pending(true).scorePendingWalks();

    verify(repository).save(first);
    verify(repository).save(second);
  }

  @Test
  void testStopsAtFirstFailure() {
    when(repository.findByStatus(WalkStatus.PENDING)).thenReturn(List.of(first, second));
    when(scorer.attempt(first)).thenReturn(ScoreAttempt.UNAVAILABLE);

    pending(true).scorePendingWalks();

    verify(scorer, times(1)).attempt(any());
    verify(repository, never()).save(any());
  }

  @Test
  void testMapNotReadySkipsOnlyThatWalk() {
    when(repository.findByStatus(WalkStatus.PENDING)).thenReturn(List.of(first, second));
    when(scorer.attempt(first)).thenReturn(ScoreAttempt.MAP_NOT_READY);
    when(scorer.attempt(second)).thenReturn(ScoreAttempt.SCORED);

    pending(true).scorePendingWalks();

    verify(repository, never()).save(first);
    verify(repository).save(second);
  }

  @Test
  void testSwitchedOffDoesNothing() {
    pending(false).scorePendingWalks();

    verifyNoInteractions(repository, scorer);
  }

  private PendingWalkScorer pending(boolean enabled) {
    return new PendingWalkScorer(
        new WalkProperties(
            "http://score",
            Duration.ofSeconds(5),
            enabled,
            "http://weather",
            Duration.ofSeconds(5),
            "http://group"),
        repository,
        scorer);
  }
}
