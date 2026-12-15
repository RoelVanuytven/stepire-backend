package be.stepire.weatherservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/** Unit tests: welke radarbeelden horen bij een wandeling? */
class FrameSelectorUnitTest {

  private static final Instant T0 = Instant.parse("2026-12-15T06:00:00Z");

  private final FrameSelector selector = new FrameSelector();

  /** Twaalf beelden om de 10 minuten: 06:00 tot 07:50. */
  private List<Instant> frames() {
    List<Instant> frames = new ArrayList<>();
    for (int i = 0; i < 12; i++) {
      frames.add(T0.plusSeconds(600L * i));
    }
    return frames;
  }

  private List<Instant> select(Instant from, Instant to, int max) {
    return selector.select(frames(), Function.identity(), from, to, max);
  }

  @Test
  void testFramesDuringTheWalkWithMargin() {
    // 06:16 tot 06:44: met 5 min speling 06:11-06:49 -> 06:20, 06:30, 06:40
    List<Instant> result = select(T0.plusSeconds(960), T0.plusSeconds(2640), 6);

    assertEquals(List.of(T0.plusSeconds(1200), T0.plusSeconds(1800), T0.plusSeconds(2400)), result);
  }

  @Test
  void testLongWalkIsSpreadOverMaxFramesIncludingFirstAndLast() {
    List<Instant> result = select(T0, T0.plusSeconds(600L * 11), 4);

    assertEquals(4, result.size());
    assertEquals(T0, result.getFirst());
    assertEquals(T0.plusSeconds(600L * 11), result.getLast());
  }

  @Test
  void testShortMomentTakesNearestFrameWithin15Minutes() {
    Instant now = T0.plusSeconds(600L * 11 + 540);

    assertEquals(List.of(T0.plusSeconds(600L * 11)), select(now, now, 6));
  }

  @Test
  void testTooOldOrTooNewGivesNothing() {
    assertTrue(select(T0.minusSeconds(3600), T0.minusSeconds(3000), 6).isEmpty());
    Instant later = T0.plusSeconds(600L * 11 + 1200);
    assertTrue(select(later, later, 6).isEmpty());
  }
}
