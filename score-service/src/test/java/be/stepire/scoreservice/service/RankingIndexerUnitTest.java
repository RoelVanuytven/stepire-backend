package be.stepire.scoreservice.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.scoreservice.config.RankingProperties;
import be.stepire.scoreservice.dto.RankingArea;
import be.stepire.scoreservice.dto.RankingLevel;
import be.stepire.scoreservice.dto.RankingsChangedEvent;
import be.stepire.scoreservice.repository.RankingRepository;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;

/** Unit tests: de rankings in Redis bijwerken. */
@ExtendWith(MockitoExtension.class)
class RankingIndexerUnitTest {

  private static final Duration TTL = Duration.ofHours(1);
  private static final RankingArea BALEN = new RankingArea(RankingLevel.MUNICIPALITY, "balen");
  private static final RankingArea MOL = new RankingArea(RankingLevel.MUNICIPALITY, "mol");

  @Mock private RankingCalculator calculator;
  @Mock private RankingRepository rankingRepository;

  private RankingIndexer indexer;

  @BeforeEach
  void setUp() {
    indexer = new RankingIndexer(calculator, rankingRepository, new RankingProperties(100, TTL));
  }

  @Test
  void testRefreshWritesEmpireAndPoints() {
    when(calculator.empire(BALEN)).thenReturn(Map.of("a", 300L));
    when(calculator.points(BALEN)).thenReturn(Map.of("a", 40L));

    indexer.refresh(BALEN);

    verify(rankingRepository).replace("ranking:municipality:balen:empire", Map.of("a", 300L), TTL);
    verify(rankingRepository).replace("ranking:municipality:balen:points", Map.of("a", 40L), TTL);
  }

  @Test
  void testRedisDownDoesNotStopTheOtherAreas() {
    when(calculator.empire(any())).thenReturn(Map.of());
    when(calculator.points(any())).thenReturn(Map.of());
    doThrow(new RedisConnectionFailureException("Redis weg"))
        .when(rankingRepository)
        .replace(eq("ranking:municipality:balen:empire"), any(), any());

    indexer.onRankingsChanged(new RankingsChangedEvent(new LinkedHashSet<>(List.of(BALEN, MOL))));

    verify(rankingRepository).replace("ranking:municipality:mol:empire", Map.of(), TTL);
  }
}
