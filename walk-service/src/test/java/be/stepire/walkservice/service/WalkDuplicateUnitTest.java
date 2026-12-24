package be.stepire.walkservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import be.stepire.walkservice.TestWalks;
import be.stepire.walkservice.dto.WalkResponse;
import be.stepire.walkservice.mapper.WalkMapper;
import be.stepire.walkservice.model.Walk;
import be.stepire.walkservice.model.WalkStatus;
import be.stepire.walkservice.repository.WalkRepository;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests: dezelfde wandeling twee keer sturen maakt geen tweede wandeling (sinds 0.20.0). De
 * app probeert opnieuw als het antwoord niet meer aankwam.
 */
@ExtendWith(MockitoExtension.class)
class WalkDuplicateUnitTest {

  @Mock private WalkRepository repository;
  @Mock private ScoreClient scoreClient;
  @Mock private WeatherClient weatherClient;
  @Mock private GroupClient groupClient;

  private WalkService service;

  @BeforeEach
  void setUp() {
    WalkMapper mapper = new WalkMapper();
    service =
        new WalkService(
            repository,
            mapper,
            new WalkValidator(),
            new WalkNamer(),
            new TrackBuilder(),
            new WalkScorer(scoreClient, mapper, new DistanceCalculator(), TestWalks.compactor()),
            weatherClient,
            groupClient,
            Clock.fixed(TestWalks.START, ZoneOffset.UTC));
  }

  @Test
  void testSameWalkAgainReturnsTheStoredWalkAndScoresNothing() {
    // Arrange
    Walk stored =
        Walk.builder()
            .walkId("w1")
            .playerId("p1")
            .name("Wandeling van 14 december")
            .startedAt(TestWalks.START)
            .endedAt(TestWalks.START.plusSeconds(600))
            .status(WalkStatus.SCORED)
            .totalPoints(96)
            .streets(List.of())
            .build();
    when(repository.findFirstByPlayerIdAndStartedAt("p1", TestWalks.START))
        .thenReturn(Optional.of(stored));

    // Act
    WalkResponse response = service.create("p1", TestWalks.walk(null, 5));

    // Assert
    assertEquals("w1", response.walkId());
    assertEquals(96, response.points());
    verify(repository, never()).save(any());
    verifyNoInteractions(scoreClient, weatherClient, groupClient);
  }

  @Test
  void testWalkWithAnotherStartIsStoredAsNew() {
    // Arrange
    when(repository.findFirstByPlayerIdAndStartedAt("p1", TestWalks.START))
        .thenReturn(Optional.empty());
    when(weatherClient.bonusFor(any(), any(), any())).thenReturn("NONE");
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());
    when(repository.save(any(Walk.class))).thenAnswer(call -> call.getArgument(0));

    // Act
    service.create("p1", TestWalks.walk(null, 5));

    // Assert
    verify(repository).save(any(Walk.class));
  }
}
