package be.stepire.groupservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import be.stepire.groupservice.config.GroupWalkRules;
import be.stepire.groupservice.dto.PlayerPosition;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Unit tests: wie wandelde 15 minuten samen binnen 40 m? */
class PresenceCalculatorUnitTest {

  private static final Instant START = Instant.parse("2026-12-15T09:00:00Z");
  private static final GroupWalkRules RULES =
      new GroupWalkRules(
          "http://score", 40, 15, Duration.ofHours(6), List.of(1.2, 1.35, 1.5), "Europe/Brussels");

  private final PresenceCalculator calculator = new PresenceCalculator(RULES);

  /**
   * {@code minutes} minuten wandelen langs de straat, met een verschuiving in meter naar het
   * oosten.
   */
  private static List<PlayerPosition> walk(
      String player, int minutes, double eastMeters, int skip) {
    List<PlayerPosition> positions = new ArrayList<>();
    for (int i = 0; i < minutes; i++) {
      double lat = 51.21 + i * 0.0006;
      double lon = 5.22 + eastMeters / 69_800.0;
      positions.add(new PlayerPosition(player, START.plusSeconds(60L * (i + skip)), lat, lon));
    }
    return positions;
  }

  @Test
  void testFifteenMinutesTogetherMakesCompanions() {
    List<PlayerPosition> all = new ArrayList<>(walk("roel", 20, 0, 0));
    all.addAll(walk("fien", 20, 25, 0));
    all.addAll(walk("tuur", 20, 120, 0));

    assertEquals(Set.of("fien"), calculator.companionsOf("roel", all));
    assertEquals(Set.of("roel", "fien"), calculator.presentPlayers(all));
  }

  @Test
  void testFourteenMinutesIsNotEnough() {
    List<PlayerPosition> all = new ArrayList<>(walk("roel", 14, 0, 0));
    all.addAll(walk("fien", 14, 10, 0));

    assertEquals(Set.of(), calculator.companionsOf("roel", all));
  }

  @Test
  void testOneMinuteLateStillCounts() {
    List<PlayerPosition> all = new ArrayList<>(walk("roel", 20, 0, 0));
    // Fien stuurt telkens net een minuut later door, maar staat op dezelfde plaats als Roel toen.
    for (PlayerPosition p : walk("fien", 20, 5, 0)) {
      all.add(new PlayerPosition("fien", p.minute().plusSeconds(60), p.lat(), p.lon()));
    }

    assertEquals(Set.of("fien"), calculator.companionsOf("roel", all));
  }

  @Test
  void testGroupBonusPerNumberOfPeople() {
    assertEquals(1.0, RULES.bonusFor(1));
    assertEquals(1.2, RULES.bonusFor(2));
    assertEquals(1.35, RULES.bonusFor(3));
    assertEquals(1.5, RULES.bonusFor(4));
    assertEquals(1.5, RULES.bonusFor(9));
  }
}
