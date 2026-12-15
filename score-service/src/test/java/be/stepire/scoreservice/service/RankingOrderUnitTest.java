package be.stepire.scoreservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.scoreservice.dto.RankedPlayer;
import be.stepire.scoreservice.dto.RankingType;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Unit tests: volgorde van een ranking en wie de titel krijgt. */
class RankingOrderUnitTest {

  private final RankingOrder order = new RankingOrder();

  private static Map<String, Long> totals(Object... pairs) {
    Map<String, Long> result = new LinkedHashMap<>();
    for (int i = 0; i < pairs.length; i += 2) {
      result.put((String) pairs[i], ((Number) pairs[i + 1]).longValue());
    }
    return result;
  }

  private static List<String> ids(List<RankedPlayer> players) {
    return players.stream().map(RankedPlayer::playerId).toList();
  }

  @Test
  void testEmpireFirstThenPointsOnEqualEmpireThenPlayersWithoutEmpire() {
    // Arrange: a en b hebben evenveel rijk; c heeft geen rijk maar wel veel punten.
    Map<String, Long> empire = totals("a", 300, "b", 300, "d", 100);
    Map<String, Long> points = totals("c", 900, "b", 80, "a", 60, "d", 10);

    // Act
    List<RankedPlayer> result = order.order(RankingType.EMPIRE, empire, points);

    // Assert
    assertEquals(List.of("b", "a", "d", "c"), ids(result));
    assertEquals(new RankedPlayer("c", 0, 900), result.getLast());
  }

  @Test
  void testPointsFirstThenEmpireOnEqualPoints() {
    Map<String, Long> empire = totals("b", 200);
    Map<String, Long> points = totals("a", 50, "b", 50, "c", 70);

    List<RankedPlayer> result = order.order(RankingType.POINTS, empire, points);

    assertEquals(List.of("c", "b", "a"), ids(result));
  }

  @Test
  void testTitleGoesToBiggestEmpireAlsoWhenSortedOnPoints() {
    List<RankedPlayer> players =
        order.order(RankingType.POINTS, totals("b", 200), totals("a", 999, "b", 5));

    assertEquals(Optional.of("b"), order.titleHolder(players));
  }

  @Test
  void testNoTitleWithoutEmpire() {
    List<RankedPlayer> players = order.order(RankingType.EMPIRE, totals(), totals("a", 10));

    assertTrue(order.titleHolder(players).isEmpty());
  }
}
