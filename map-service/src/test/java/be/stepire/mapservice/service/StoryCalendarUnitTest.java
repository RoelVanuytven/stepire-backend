package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.mapservice.dto.Anniversary;
import be.stepire.mapservice.dto.StreetBirthday;
import be.stepire.mapservice.model.StoryDateKind;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests van de regels voor jarige straten (x3, x5 bij een rond jubileum). */
class StoryCalendarUnitTest {

  private final StoryCalendar calendar = new StoryCalendar();

  @Test
  void testBirthdayGivesTimesThree() {
    StreetBirthday birthday =
        calendar
            .birthdayOn(
                "Pieter", List.of(date(StoryDateKind.GEBOORTE, 3, 19, 1850)), day(2026, 3, 19))
            .orElseThrow();

    assertEquals(3, birthday.multiplier());
    assertEquals(176, birthday.years());
    assertEquals("Pieter", birthday.title());
  }

  @Test
  void testRoundJubileeGivesTimesFive() {
    assertEquals(
        5,
        calendar
            .birthdayOn("X", List.of(date(StoryDateKind.STERFDAG, 12, 15, 1826)), day(2026, 12, 15))
            .orElseThrow()
            .multiplier());
    assertEquals(
        5,
        calendar
            .birthdayOn("X", List.of(date(StoryDateKind.GEBOORTE, 6, 1, 1876)), day(2026, 6, 1))
            .orElseThrow()
            .multiplier());
  }

  @Test
  void testFiftyYearsIsNoJubilee() {
    assertEquals(3, StoryCalendar.multiplierFor(50));
    assertEquals(3, StoryCalendar.multiplierFor(125));
    assertEquals(5, StoryCalendar.multiplierFor(100));
    assertEquals(3, StoryCalendar.multiplierFor(null));
  }

  @Test
  void testFeastDayHasNoYears() {
    StreetBirthday birthday =
        calendar
            .birthdayOn(
                "Sint-Jozef", List.of(date(StoryDateKind.FEESTDAG, 3, 19, null)), day(2026, 3, 19))
            .orElseThrow();

    assertNull(birthday.years());
    assertEquals(3, birthday.multiplier());
  }

  @Test
  void testOtherDayIsNoBirthday() {
    assertTrue(
        calendar
            .birthdayOn("X", List.of(date(StoryDateKind.GEBOORTE, 3, 19, 1850)), day(2026, 3, 20))
            .isEmpty());
    assertTrue(calendar.birthdayOn("X", null, day(2026, 3, 20)).isEmpty());
  }

  @Test
  void testLeapDayIsCelebratedOnFebruary28() {
    List<Anniversary> leap = List.of(date(StoryDateKind.GEBOORTE, 2, 29, 1904));

    assertTrue(calendar.birthdayOn("X", leap, day(2026, 2, 28)).isPresent());
    assertTrue(calendar.birthdayOn("X", leap, day(2028, 2, 28)).isEmpty());
    assertTrue(calendar.birthdayOn("X", leap, day(2028, 2, 29)).isPresent());
  }

  @Test
  void testFutureOrSameYearIsIgnoredAndHighestWins() {
    assertTrue(
        calendar
            .birthdayOn("X", List.of(date(StoryDateKind.GEBEURTENIS, 5, 5, 2026)), day(2026, 5, 5))
            .isEmpty());

    StreetBirthday best =
        calendar
            .birthdayOn(
                "X",
                List.of(
                    date(StoryDateKind.FEESTDAG, 5, 5, null),
                    date(StoryDateKind.GEBEURTENIS, 5, 5, 1826)),
                day(2026, 5, 5))
            .orElseThrow();
    assertEquals(5, best.multiplier());
    assertEquals(StoryDateKind.GEBEURTENIS, best.kind());
  }

  private static Anniversary date(StoryDateKind kind, int month, int day, Integer year) {
    return new Anniversary(kind, month, day, year);
  }

  private static LocalDate day(int year, int month, int day) {
    return LocalDate.of(year, month, day);
  }
}
