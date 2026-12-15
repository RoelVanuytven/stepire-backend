package be.stepire.scoreservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.scoreservice.config.RankingProperties;
import be.stepire.scoreservice.dto.PlayerSummary;
import be.stepire.scoreservice.dto.RankingArea;
import be.stepire.scoreservice.dto.RankingEntryResponse;
import be.stepire.scoreservice.dto.RankingLevel;
import be.stepire.scoreservice.exception.InvalidRankingException;
import be.stepire.scoreservice.repository.RankingRepository;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests: de ranking zoals de app ze krijgt. */
@ExtendWith(MockitoExtension.class)
class RankingQueryServiceUnitTest {

  private static final RankingArea OLMEN = new RankingArea(RankingLevel.DISTRICT, "balen-olmen");
  private static final String EMPIRE_KEY = "ranking:district:balen-olmen:empire";
  private static final String POINTS_KEY = "ranking:district:balen-olmen:points";

  @Mock private RankingRepository rankingRepository;
  @Mock private RankingIndexer rankingIndexer;
  @Mock private PlayerClient playerClient;

  private RankingQueryService service;

  @BeforeEach
  void setUp() {
    service =
        new RankingQueryService(
            rankingRepository,
            rankingIndexer,
            new RankingOrder(),
            playerClient,
            new RankingProperties(2, Duration.ofHours(1)));
  }

  private void redisHas(Map<String, Long> empire, Map<String, Long> points) {
    when(rankingRepository.exists(POINTS_KEY)).thenReturn(true);
    when(rankingRepository.readDescending(EMPIRE_KEY)).thenReturn(empire);
    when(rankingRepository.readDescending(POINTS_KEY)).thenReturn(points);
  }

  private void players(String... ids) {
    Map<String, PlayerSummary> result = new LinkedHashMap<>();
    for (String id : ids) {
      result.put(id, new PlayerSummary(id, "Speler-" + id, "#C4552D"));
    }
    when(playerClient.lookup(any())).thenReturn(result);
  }

  @Test
  void testRankingWithTitleAndMe() {
    // Arrange
    redisHas(Map.of("a", 300L), Map.of("a", 40L, "b", 90L));
    players("a", "b");

    // Act
    List<RankingEntryResponse> result = service.ranking("district", "balen-olmen", null, null, "b");

    // Assert
    assertEquals(2, result.size());
    assertEquals(
        new RankingEntryResponse(1, "Speler-a", "#C4552D", 300, 40, "Baron", false), result.get(0));
    assertEquals(
        new RankingEntryResponse(2, "Speler-b", "#C4552D", 0, 90, null, true), result.get(1));
    verify(rankingIndexer, never()).refresh(any());
  }

  @Test
  void testMissingRankingIsBuiltFirst() {
    when(rankingRepository.exists(POINTS_KEY)).thenReturn(false);
    when(rankingRepository.readDescending(any())).thenReturn(Map.of());
    players();

    assertTrue(service.ranking("district", "balen-olmen", "points", null, "a").isEmpty());
    verify(rankingIndexer).refresh(OLMEN);
  }

  @Test
  void testUnknownPlayersStayWithPlaceholderAndSearchKeepsRankAndLimit() {
    redisHas(Map.of(), Map.of("x", 99L, "a", 50L, "b", 40L, "c", 30L));
    players("a", "b", "c");

    List<RankingEntryResponse> all = service.ranking("district", "balen-olmen", "points", "", "a");
    List<RankingEntryResponse> found =
        service.ranking("district", "balen-olmen", "points", " speler-C ", "a");

    assertEquals(2, all.size());
    assertEquals("Onbekende speler", all.getFirst().playerName());
    assertEquals("Speler-a", all.get(1).playerName());
    assertEquals(2, all.get(1).rank());
    assertEquals(1, found.size());
    assertEquals(4, found.getFirst().rank());
    assertNull(found.getFirst().title());
  }

  @Test
  void testUnknownLevelOrTypeIsRefused() {
    assertThrows(
        InvalidRankingException.class, () -> service.ranking("province", "x", null, null, "a"));
    assertThrows(
        InvalidRankingException.class,
        () -> service.ranking("district", "x", "snelheid", null, "a"));
  }
}
