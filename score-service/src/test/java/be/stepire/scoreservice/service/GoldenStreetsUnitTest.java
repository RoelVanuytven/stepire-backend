package be.stepire.scoreservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.scoreservice.config.GoldenStreets;
import java.time.LocalDate;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Unit tests: gouden straten. */
class GoldenStreetsUnitTest {

  private static final LocalDate DAY = LocalDate.of(2026, 12, 15);

  @Test
  void testAboutOneInEveryHundredFiftyIsGolden() {
    long golden =
        IntStream.range(0, 15_000)
            .filter(i -> GoldenStreets.isGolden("balen-wezel-straat-" + i, DAY, 150))
            .count();

    assertTrue(golden > 60 && golden < 140, "ongeveer 100 van de 15 000: " + golden);
  }

  @Test
  void testTheSameAnswerEveryTimeButAnotherSetTheNextDay() {
    long same =
        IntStream.range(0, 3000)
            .filter(i ->
                GoldenStreets.isGolden("s-" + i, DAY, 150)
                    && GoldenStreets.isGolden("s-" + i, DAY.plusDays(1), 150))
            .count();
    assertEquals(
        GoldenStreets.isGolden("balen-wezel-middenstraat", DAY, 150),
        GoldenStreets.isGolden("balen-wezel-middenstraat", DAY, 150));
    assertEquals(false, GoldenStreets.isGolden("balen-wezel-middenstraat", DAY, 0));
    assertTrue(same < 3, "bijna nooit twee dagen na elkaar goud: " + same);
  }
}
