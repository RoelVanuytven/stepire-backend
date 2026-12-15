package be.stepire.mapservice.mapper;

import be.stepire.mapservice.dto.StoryDateResponse;
import be.stepire.mapservice.dto.StreetBirthday;
import be.stepire.mapservice.dto.StreetStoryResponse;
import be.stepire.mapservice.model.StoryDate;
import be.stepire.mapservice.model.Street;
import be.stepire.mapservice.model.StreetStory;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Zet een straatverhaal om naar wat de app krijgt, met Nederlandse teksten bij de dagen. */
@Component
public class StoryMapper {

  /** Status: je wandelde de straat al, alles is zichtbaar. */
  public static final String UNLOCKED = "UNLOCKED";

  /** Status: er is een verhaal, maar wandel de straat eerst. */
  public static final String LOCKED = "LOCKED";

  /** Status: nog geen verhaal. */
  public static final String NONE = "NONE";

  private static final List<String> MONTHS =
      List.of(
          "januari",
          "februari",
          "maart",
          "april",
          "mei",
          "juni",
          "juli",
          "augustus",
          "september",
          "oktober",
          "november",
          "december");

  /**
   * Een straat zonder verhaal.
   *
   * @param street de straat
   * @param suggestUrl link naar MapComplete
   * @return het antwoord
   */
  public StreetStoryResponse none(Street street, String suggestUrl) {
    return new StreetStoryResponse(
        street.getStreetId(),
        street.getName(),
        NONE,
        null,
        null,
        null,
        null,
        null,
        List.of(),
        null,
        suggestUrl);
  }

  /**
   * Een verhaal dat nog op slot zit: enkel de naamgever en of de straat vandaag jarig is.
   *
   * @param street de straat
   * @param story het verhaal
   * @param birthday vandaag jarig, of null
   * @param suggestUrl link naar MapComplete
   * @return het antwoord
   */
  public StreetStoryResponse locked(
      Street street, StreetStory story, StreetBirthday birthday, String suggestUrl) {
    return new StreetStoryResponse(
        street.getStreetId(),
        street.getName(),
        LOCKED,
        story.getTitle(),
        null,
        null,
        null,
        story.getSource(),
        List.of(),
        birthday,
        suggestUrl);
  }

  /**
   * Het volledige verhaal.
   *
   * @param street de straat
   * @param story het verhaal
   * @param dates de dagen
   * @param birthday vandaag jarig, of null
   * @param suggestUrl link naar MapComplete
   * @return het antwoord
   */
  public StreetStoryResponse unlocked(
      Street street,
      StreetStory story,
      List<StoryDate> dates,
      StreetBirthday birthday,
      String suggestUrl) {
    return new StreetStoryResponse(
        street.getStreetId(),
        street.getName(),
        UNLOCKED,
        story.getTitle(),
        story.getDescription(),
        story.getText(),
        story.getWikipediaUrl(),
        story.getSource(),
        dates.stream().map(StoryMapper::toResponse).toList(),
        birthday,
        suggestUrl);
  }

  /**
   * Een dag met tekst, bv. "geboren op 19 maart 1826".
   *
   * @param date de dag
   * @return de dag voor de app
   */
  public static StoryDateResponse toResponse(StoryDate date) {
    return new StoryDateResponse(
        date.getKind(), date.getMonth(), date.getDay(), date.getYear(), label(date));
  }

  /**
   * De tekst bij een dag.
   *
   * @param date de dag
   * @return bv. "gestorven op 2 mei 1900" of "feestdag op 19 maart"
   */
  static String label(StoryDate date) {
    String day = date.getDay() + " " + MONTHS.get(date.getMonth() - 1);
    String withYear = date.getYear() == null ? day : day + " " + date.getYear();
    return switch (date.getKind()) {
      case GEBOORTE -> "geboren op " + withYear;
      case STERFDAG -> "gestorven op " + withYear;
      case FEESTDAG -> "feestdag op " + day;
      case GEBEURTENIS -> "gebeurd op " + withYear;
    };
  }

  /**
   * Link naar MapComplete (thema etymologie), ingezoomd op een punt.
   *
   * @param lat breedtegraad
   * @param lon lengtegraad
   * @return de link
   */
  public static String mapCompleteUrl(double lat, double lon) {
    return String.format(
        Locale.ROOT, "https://mapcomplete.org/etymology?z=18&lat=%.5f&lon=%.5f", lat, lon);
  }
}
