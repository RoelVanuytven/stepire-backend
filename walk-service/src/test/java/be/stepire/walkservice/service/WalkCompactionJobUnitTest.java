package be.stepire.walkservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import be.stepire.walkservice.TestWalks;
import be.stepire.walkservice.model.GpsPointValue;
import be.stepire.walkservice.model.Walk;
import be.stepire.walkservice.model.WalkStatus;
import be.stepire.walkservice.repository.WalkRepository;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests van de taak die oudere wandelingen inkort. */
class WalkCompactionJobUnitTest {

  private final WalkRepository repository = mock(WalkRepository.class);

  @Test
  void testOldScoredWalksAreCompactedAndSaved() {
    Walk old = scoredWithPoints();
    when(repository.findFirst100ByStatusAndPointsIsNotNull(WalkStatus.SCORED))
        .thenReturn(List.of(old))
        .thenReturn(List.of());

    int done = job(true).compactOldWalks();

    assertEquals(1, done);
    verify(repository).saveAll(List.of(old));
  }

  @Test
  void testNothingToDoSavesNothing() {
    when(repository.findFirst100ByStatusAndPointsIsNotNull(WalkStatus.SCORED))
        .thenReturn(List.of());

    assertEquals(0, job(true).compactOldWalks());
    verify(repository, never()).saveAll(any());
  }

  @Test
  void testSwitchedOffDoesNothing() {
    assertEquals(0, job(false).compactOldWalks());
    verifyNoInteractions(repository);
  }

  private WalkCompactionJob job(boolean enabled) {
    return new WalkCompactionJob(repository, TestWalks.compactor(), enabled);
  }

  private Walk scoredWithPoints() {
    return Walk.builder()
        .walkId("oud")
        .status(WalkStatus.SCORED)
        .points(
            List.of(
                new GpsPointValue(51.17, 5.17, TestWalks.START, 6),
                new GpsPointValue(51.17, 5.171, TestWalks.START.plusSeconds(10), 6)))
        .build();
  }
}
