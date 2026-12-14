package be.stepire.walkservice.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import be.stepire.walkservice.exception.InvalidWalkException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Unit tests van de controle op begin en einde. */
class WalkValidatorUnitTest {

  private final WalkValidator validator = new WalkValidator();
  private final Instant start = Instant.parse("2026-12-14T14:00:00Z");

  @Test
  void testNormalWalkIsAccepted() {
    assertDoesNotThrow(() -> validator.validate(start, start.plusSeconds(3600)));
  }

  @Test
  void testExactlyTwelveHoursIsAccepted() {
    assertDoesNotThrow(() -> validator.validate(start, start.plusSeconds(12 * 3600)));
  }

  @Test
  void testEndBeforeOrAtStartIsRejected() {
    assertThrows(InvalidWalkException.class, () -> validator.validate(start, start));
    assertThrows(
        InvalidWalkException.class, () -> validator.validate(start, start.minusSeconds(1)));
  }

  @Test
  void testLongerThanTwelveHoursIsRejected() {
    assertThrows(
        InvalidWalkException.class,
        () -> validator.validate(start, start.plusSeconds(12 * 3600 + 1)));
  }
}
