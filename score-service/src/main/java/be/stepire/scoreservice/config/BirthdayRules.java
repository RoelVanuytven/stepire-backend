package be.stepire.scoreservice.config;

import be.stepire.scoreservice.dto.Anniversary;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;

/**
 * Jarige straten: op de geboortedag, sterfdag of feestdag van de naamgever (of de datum van de
 * gebeurtenis) telt de straat x3, bij een rond jubileum (100, 150, 200 … jaar) x5. Wie op 29
 * februari jarig is, viert in andere jaren op 28 februari. De map-service rekent met dezelfde
 * regels ({@code StoryCalendar}); pas ze samen aan.
 */
public final class BirthdayRules {

  /** Gewone verjaardag. */
  public static final int BIRTHDAY_MULTIPLIER = 3;

  /** Rond jubileum. */
  public static final int JUBILEE_MULTIPLIER = 5;

  private BirthdayRules() {}

  /**
   * De vermenigvuldiger van een straat op een dag (de hoogste als er meer dan één datum valt).
   *
   * @param anniversaries de dagen van de straat, of null
   * @param day de dag van de wandeling
   * @return 1 (niet jarig), 3 of 5
   */
  public static int multiplier(List<Anniversary> anniversaries, LocalDate day) {
    if (anniversaries == null) {
      return 1;
    }
    int best = 1;
    for (Anniversary date : anniversaries) {
      if (!falls(date, day)) {
        continue;
      }
      Integer years = date.year() == null ? null : day.getYear() - date.year();
      if (years != null && years <= 0) {
        continue;
      }
      boolean jubilee = years != null && years >= 100 && years % 50 == 0;
      best = Math.max(best, jubilee ? JUBILEE_MULTIPLIER : BIRTHDAY_MULTIPLIER);
    }
    return best;
  }

  private static boolean falls(Anniversary date, LocalDate day) {
    if (date.month() == day.getMonthValue() && date.day() == day.getDayOfMonth()) {
      return true;
    }
    return date.month() == 2
        && date.day() == 29
        && !day.isLeapYear()
        && day.getMonth() == Month.FEBRUARY
        && day.getDayOfMonth() == 28;
  }
}
