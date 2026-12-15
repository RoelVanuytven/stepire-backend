package be.stepire.walkservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.walkservice.TestWalks;
import be.stepire.walkservice.dto.PresenceResponse;
import be.stepire.walkservice.dto.ScoreWalkRequest;
import be.stepire.walkservice.dto.WalkRequest;
import be.stepire.walkservice.dto.WalkResponse;
import be.stepire.walkservice.dto.WalkUpdateRequest;
import be.stepire.walkservice.exception.InvalidWalkException;
import be.stepire.walkservice.exception.WalkNotFoundException;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

/** Unit tests van de servicelaag van de wandelingen, met een nagemaakte databank. */
@ExtendWith(MockitoExtension.class)
class WalkServiceUnitTest {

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
  void testCreateStoresWalkWithResultAndTrack() {
    // Arrange
    when(weatherClient.bonusFor(any(), any(), any())).thenReturn("NONE");
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());
    when(repository.save(any(Walk.class))).thenAnswer(call -> call.getArgument(0));

    // Act
    WalkResponse response = service.create("p1", TestWalks.walk(null, 5));

    // Assert
    ArgumentCaptor<Walk> saved = ArgumentCaptor.forClass(Walk.class);
    verify(repository).save(saved.capture());
    assertEquals("p1", saved.getValue().getPlayerId());
    // Na het scoren zuinig bewaard: geen ruwe punten meer, enkel het ingekorte spoor.
    assertNull(saved.getValue().getPoints());
    assertEquals(5, saved.getValue().getRawPointCount());
    assertEquals(WalkStatus.SCORED, saved.getValue().getStatus());
    assertEquals("Wandeling van 14 december", response.name());
    assertEquals(96, response.points());
    assertEquals("SCORED", response.status());
    assertEquals("NONE", response.weatherBonus());
    // Een rechte lijn: enkel begin en einde blijven over.
    assertEquals(2, response.track().size());
    assertEquals(List.of(5.17, 51.17), response.track().getFirst());
  }

  @Test
  void testCreateWithEndBeforeStartSavesNothing() {
    WalkRequest wrong =
        new WalkRequest(null, TestWalks.START, TestWalks.START, TestWalks.walk(null, 3).points());

    assertThrows(InvalidWalkException.class, () -> service.create("p1", wrong));

    verify(repository, never()).save(any());
  }

  @Test
  void testListWithoutQuerySortsNewestFirstAndHasNoTrack() {
    when(repository.findByPlayerId(eq("p1"), any(Sort.class))).thenReturn(List.of(walk()));

    List<WalkResponse> result = service.list("p1", " ", "date");

    assertEquals(1, result.size());
    assertNull(result.getFirst().track());
    ArgumentCaptor<Sort> sort = ArgumentCaptor.forClass(Sort.class);
    verify(repository).findByPlayerId(eq("p1"), sort.capture());
    assertEquals(Sort.Direction.DESC, sort.getValue().getOrderFor("startedAt").getDirection());
  }

  @Test
  void testListWithQueryAndPointsSortSearchesByNameAndSortsOnPointsFirst() {
    when(repository.findByPlayerIdAndNameContainingIgnoreCase(eq("p1"), eq("avond"), any()))
        .thenReturn(List.of());

    service.list("p1", " avond ", "points");

    ArgumentCaptor<Sort> sort = ArgumentCaptor.forClass(Sort.class);
    verify(repository)
        .findByPlayerIdAndNameContainingIgnoreCase(eq("p1"), eq("avond"), sort.capture());
    assertEquals("totalPoints", sort.getValue().iterator().next().getProperty());
  }

  @Test
  void testGetOtherPlayersWalkIsNotFound() {
    when(repository.findByWalkIdAndPlayerId("w1", "p2")).thenReturn(Optional.empty());

    assertThrows(WalkNotFoundException.class, () -> service.get("p2", "w1"));
  }

  @Test
  void testUpdateTrimsNameAndClearsEmptyNote() {
    Walk walk = walk();
    when(repository.findByWalkIdAndPlayerId("w1", "p1")).thenReturn(Optional.of(walk));
    when(repository.save(walk)).thenReturn(walk);

    WalkResponse response = service.update("p1", "w1", new WalkUpdateRequest(" Ronde ", "  "));

    assertEquals("Ronde", response.name());
    assertNull(response.note());
  }

  @Test
  void testDeleteRemovesOwnWalk() {
    Walk walk = walk();
    when(repository.findByWalkIdAndPlayerId("w1", "p1")).thenReturn(Optional.of(walk));

    service.delete("p1", "w1");

    verify(repository).delete(walk);
  }

  @Test
  void testDeleteAllOfPlayer() {
    service.deleteAllOf("p1");

    verify(repository).deleteByPlayerId("p1");
  }

  private Walk walk() {
    return Walk.builder()
        .walkId("w1")
        .playerId("p1")
        .name("Avondwandeling")
        .startedAt(TestWalks.START)
        .endedAt(TestWalks.START.plusSeconds(60))
        .status(WalkStatus.SCORED)
        .streets(List.of())
        .build();
  }

  @Test
  void testCreateAsksTheWeatherBonusAndPassesItToTheScoreService() {
    when(weatherClient.bonusFor(any(), any(), any())).thenReturn("RAIN");
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());
    when(repository.save(any(Walk.class))).thenAnswer(call -> call.getArgument(0));

    WalkResponse response = service.create("p1", TestWalks.walk(null, 5));

    ArgumentCaptor<ScoreWalkRequest> sent = ArgumentCaptor.forClass(ScoreWalkRequest.class);
    verify(scoreClient).score(sent.capture());
    assertEquals("RAIN", sent.getValue().weatherBonus());
    assertEquals("RAIN", response.weatherBonus());
  }

  @Test
  void testGroupWalkAsksPresenceAndPassesTheGroupBonus() {
    when(weatherClient.bonusFor(any(), any(), any())).thenReturn("NONE");
    when(groupClient.presence("gw-1", "p1")).thenReturn(new PresenceResponse(3, 1.35));
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());
    when(repository.save(any(Walk.class))).thenAnswer(call -> call.getArgument(0));
    WalkRequest walk = TestWalks.walk(null, 5);

    WalkResponse response =
        service.create(
            "p1",
            new WalkRequest(walk.name(), walk.startedAt(), walk.endedAt(), walk.points(), "gw-1"));

    ArgumentCaptor<ScoreWalkRequest> sent = ArgumentCaptor.forClass(ScoreWalkRequest.class);
    verify(scoreClient).score(sent.capture());
    assertEquals(1.35, sent.getValue().groupMultiplier());
    assertEquals(3, response.groupSize());
  }
}
