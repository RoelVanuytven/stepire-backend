package be.stepire.walkservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.walkservice.TestWalks;
import be.stepire.walkservice.dto.ScoreWalkRequest;
import be.stepire.walkservice.mapper.WalkMapper;
import be.stepire.walkservice.model.Walk;
import be.stepire.walkservice.model.WalkStatus;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/** Unit tests: wat gebeurt er als de score-service antwoordt, en als ze plat ligt? */
class WalkScorerUnitTest {

  private final ScoreClient scoreClient = mock(ScoreClient.class);
  private final WalkMapper mapper = new WalkMapper();
  private final WalkScorer scorer =
      new WalkScorer(scoreClient, mapper, new DistanceCalculator(), TestWalks.compactor());

  @Test
  void testScoredWalkGetsResultAndStatusScored() {
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());
    Walk walk = walk();

    boolean scored = scorer.tryScore(walk);

    assertTrue(scored);
    assertEquals(WalkStatus.SCORED, walk.getStatus());
    assertEquals(96, walk.getTotalPoints());
    assertEquals(480, walk.getDistanceMeters());
    assertEquals("Kerkstraat", walk.getStreets().getFirst().name());
    assertTrue(walk.getStreets().getFirst().conquered());
  }

  @Test
  void testScoreRequestCarriesWalkPlayerAndAllPoints() {
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());

    scorer.tryScore(walk());

    ArgumentCaptor<ScoreWalkRequest> sent = ArgumentCaptor.forClass(ScoreWalkRequest.class);
    verify(scoreClient).score(sent.capture());
    assertEquals("wandeling-1", sent.getValue().walkId());
    assertEquals("speler-1", sent.getValue().playerId());
    assertEquals(40, sent.getValue().points().size());
  }

  @Test
  void testUnreachableScoreServiceGivesPendingWithRawDistance() {
    when(scoreClient.score(any())).thenThrow(new ResourceAccessException("plat"));
    Walk walk = walk();

    boolean scored = scorer.tryScore(walk);

    assertFalse(scored);
    assertEquals(WalkStatus.PENDING, walk.getStatus());
    assertEquals(0, walk.getTotalPoints());
    // 39 stukjes van 0,00017 graden lengte op 51,17 NB: ongeveer 464 meter.
    assertEquals(464, walk.getDistanceMeters(), 3);
  }

  @Test
  void testScoredWalkKeepsOnlyTheShortenedTrack() {
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());
    Walk walk = walk();

    scorer.tryScore(walk);

    assertNull(walk.getPoints());
    assertEquals(40, walk.getRawPointCount());
    assertEquals(2, walk.getTrack().getCoordinates().size());
  }

  @Test
  void testMapNotReadyKeepsTheWalkPendingAndSaysWhy() {
    when(scoreClient.score(any()))
        .thenThrow(
            HttpServerErrorException.create(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Service Unavailable",
                HttpHeaders.EMPTY,
                "{\"code\":\"MAP_NOT_READY\"}".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8));
    Walk walk = walk();

    assertEquals(ScoreAttempt.MAP_NOT_READY, scorer.attempt(walk));
    assertEquals(WalkStatus.PENDING, walk.getStatus());
    assertEquals(40, walk.getPoints().size());
  }

  @Test
  void testOtherServerErrorIsUnavailable() {
    when(scoreClient.score(any()))
        .thenThrow(
            HttpServerErrorException.create(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Service Unavailable",
                HttpHeaders.EMPTY,
                "{\"code\":\"MAP_UNAVAILABLE\"}".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8));

    assertEquals(ScoreAttempt.UNAVAILABLE, scorer.attempt(walk()));
  }

  private Walk walk() {
    return Walk.builder()
        .walkId("wandeling-1")
        .playerId("speler-1")
        .startedAt(TestWalks.START)
        .endedAt(TestWalks.START.plusSeconds(400))
        .points(mapper.toValues(TestWalks.walk(null, 40).points()))
        .build();
  }
}
