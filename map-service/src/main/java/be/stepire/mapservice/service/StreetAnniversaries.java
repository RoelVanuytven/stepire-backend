package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.Anniversary;
import be.stepire.mapservice.dto.StreetBirthday;
import be.stepire.mapservice.dto.StreetDates;
import be.stepire.mapservice.model.StoryDate;
import be.stepire.mapservice.model.StreetStory;
import be.stepire.mapservice.repository.StoryDateRepository;
import be.stepire.mapservice.repository.StreetStoryRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Zoekt voor een reeks straten op wanneer ze jarig zijn, voor de kaart: zo krijgt elke straat
 * {@code birthday} (vandaag) en {@code anniversaries} (alle dagen) mee.
 */
@Component
@RequiredArgsConstructor
public class StreetAnniversaries {

  /** De dag wisselt om middernacht in België, net als bij de score-service. */
  static final ZoneId ZONE = ZoneId.of("Europe/Brussels");

  private final StreetStoryRepository storyRepository;
  private final StoryDateRepository dateRepository;
  private final StoryCalendar storyCalendar;
  private final Clock clock;

  /**
   * De dagen per straat. Straten zonder dagen ontbreken (twee kleine queries per vak).
   *
   * @param streetIds de straten
   * @return dagen en naamgever per straat
   */
  public Map<String, StreetDates> forStreets(Collection<String> streetIds) {
    if (streetIds.isEmpty()) {
      return Map.of();
    }
    List<StoryDate> dates = dateRepository.findByStreetIdIn(streetIds);
    if (dates.isEmpty()) {
      return Map.of();
    }
    Map<String, List<Anniversary>> perStreet =
        dates.stream()
            .collect(
                Collectors.groupingBy(
                    StoryDate::getStreetId,
                    Collectors.mapping(StreetAnniversaries::toAnniversary, Collectors.toList())));
    Map<String, String> titles =
        storyRepository.findByStreetIdIn(perStreet.keySet()).stream()
            .collect(Collectors.toMap(StreetStory::getStreetId, StreetStory::getTitle));
    Map<String, StreetDates> result = new HashMap<>();
    perStreet.forEach(
        (streetId, list) -> result.put(streetId, new StreetDates(titles.get(streetId), list)));
    return result;
  }

  /**
   * Is de straat vandaag jarig?
   *
   * @param dates de dagen van de straat, of null
   * @return de verjaardag, of null
   */
  public StreetBirthday birthdayToday(StreetDates dates) {
    if (dates == null) {
      return null;
    }
    return storyCalendar.birthdayOn(dates.title(), dates.anniversaries(), today()).orElse(null);
  }

  /**
   * Vandaag in België.
   *
   * @return de datum
   */
  public LocalDate today() {
    return LocalDate.now(clock.withZone(ZONE));
  }

  /**
   * Zet een bewaarde dag om.
   *
   * @param date de dag uit de databank
   * @return dezelfde dag als record
   */
  public static Anniversary toAnniversary(StoryDate date) {
    return new Anniversary(date.getKind(), date.getMonth(), date.getDay(), date.getYear());
  }
}
