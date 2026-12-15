package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.Anniversary;
import be.stepire.mapservice.dto.StreetBirthday;
import java.time.LocalDate;
import java.time.Month;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Wanneer is een straat jarig, en hoeveel telt ze dan?
 *
 * <ul>
 *   <li>Jarig = de geboortedag, sterfdag, feestdag of datum van de gebeurtenis valt vandaag: x3.
 *   <li>Rond jubileum = 100, 150, 200 … jaar geleden: x5.
 *   <li>Wie op 29 februari jarig is, viert in andere jaren op 28 februari.
 * </ul>
 *
 * <p>De score-service rekent met dezelfde regels ({@code BirthdayRules}); pas ze samen aan.
 */
@Component
public class StoryCalendar {

  /** Punten op een gewone verjaardag. */
  public static final int BIRTHDAY_MULTIPLIER = 3;

  /** Punten op een rond jubileum. */
  public static final int JUBILEE_MULTIPLIER = 5;

  /** Een jubileum telt vanaf zoveel jaar ... */
  static final int JUBILEE_FROM_YEARS = 100;

  /** ... en dan om de zoveel jaar. */
  static final int JUBILEE_EVERY_YEARS = 50;

  /**
   * Is de straat op die dag jarig? Bij meer dan één datum wint de hoogste vermenigvuldiger.
   *
   * @param title naar wie of wat de straat genoemd is
   * @param dates de dagen van de straat
   * @param day de dag
   * @return de verjaardag, of leeg
   */
  public Optional<StreetBirthday> birthdayOn(String title, List<Anniversary> dates, LocalDate day) {
    if (dates == null) {
      return Optional.empty();
    }
    return dates.stream()
        .filter(date -> falls(date, day))
        .map(date -> toBirthday(title, date, day))
        .filter(birthday -> birthday.years() == null || birthday.years() > 0)
        .max(Comparator.comparingInt(StreetBirthday::multiplier));
  }

  /**
   * Valt de datum op die dag van het jaar?
   *
   * @param date de datum
   * @param day de dag
   * @return ja of nee
   */
  public static boolean falls(Anniversary date, LocalDate day) {
    if (date.month() == day.getMonthValue() && date.day() == day.getDayOfMonth()) {
      return true;
    }
    return date.month() == 2
        && date.day() == 29
        && !day.isLeapYear()
        && day.getMonth() == Month.FEBRUARY
        && day.getDayOfMonth() == 28;
  }

  /**
   * Vermenigvuldiger voor zoveel jaar.
   *
   * @param years jaren geleden, of null (feestdag)
   * @return 5 bij een rond jubileum, anders 3
   */
  public static int multiplierFor(Integer years) {
    return years != null && years >= JUBILEE_FROM_YEARS && years % JUBILEE_EVERY_YEARS == 0
        ? JUBILEE_MULTIPLIER
        : BIRTHDAY_MULTIPLIER;
  }

  private static StreetBirthday toBirthday(String title, Anniversary date, LocalDate day) {
    Integer years = date.year() == null ? null : day.getYear() - date.year();
    return new StreetBirthday(title, date.kind(), years, multiplierFor(years));
  }
}
