package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.JubileeResponse;
import be.stepire.mapservice.model.StoryDate;
import be.stepire.mapservice.model.Street;
import be.stepire.mapservice.model.StreetStory;
import be.stepire.mapservice.repository.StoryDateRepository;
import be.stepire.mapservice.repository.StreetRepository;
import be.stepire.mapservice.repository.StreetStoryRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Welke straten hebben op een dag een rond jubileum (100, 150, 200 … jaar, x5)? De score-service
 * vraagt dat elke nacht voor morgen, voor de melding vooraf.
 */
@Service
@RequiredArgsConstructor
public class StoryJubileeService {

  private final StreetRepository streetRepository;
  private final StreetStoryRepository storyRepository;
  private final StoryDateRepository dateRepository;

  /**
   * Straten met een rond jubileum op een dag.
   *
   * @param day de dag
   * @return de straten (één keer, ook met meer dan één datum)
   */
  @Transactional(readOnly = true)
  public List<JubileeResponse> jubilees(LocalDate day) {
    List<StoryDate> dates =
        new ArrayList<>(dateRepository.findByMonthAndDay(day.getMonthValue(), day.getDayOfMonth()));
    if (!day.isLeapYear() && day.getMonthValue() == 2 && day.getDayOfMonth() == 28) {
      dates.addAll(dateRepository.findByMonthAndDay(2, 29));
    }
    Map<String, StoryDate> best = new LinkedHashMap<>();
    for (StoryDate date : dates) {
      Integer years = date.getYear() == null ? null : day.getYear() - date.getYear();
      if (StoryCalendar.multiplierFor(years) == StoryCalendar.JUBILEE_MULTIPLIER) {
        best.putIfAbsent(date.getStreetId(), date);
      }
    }
    if (best.isEmpty()) {
      return List.of();
    }
    Map<String, Street> streets =
        streetRepository.findByStreetIdIn(best.keySet()).stream()
            .collect(Collectors.toMap(Street::getStreetId, Function.identity()));
    Map<String, String> titles =
        storyRepository.findByStreetIdIn(best.keySet()).stream()
            .collect(Collectors.toMap(StreetStory::getStreetId, StreetStory::getTitle));
    return best.values().stream()
        .filter(date -> streets.containsKey(date.getStreetId()))
        .map(date -> toResponse(streets.get(date.getStreetId()), date, titles, day))
        .toList();
  }

  private static JubileeResponse toResponse(
      Street street, StoryDate date, Map<String, String> titles, LocalDate day) {
    return new JubileeResponse(
        street.getStreetId(),
        street.getName(),
        street.getDistrict().getMunicipalityId(),
        titles.get(street.getStreetId()),
        date.getKind(),
        day.getYear() - date.getYear(),
        StoryCalendar.JUBILEE_MULTIPLIER);
  }
}
