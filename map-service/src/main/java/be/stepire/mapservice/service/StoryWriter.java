package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.Anniversary;
import be.stepire.mapservice.dto.NamesakeInfo;
import be.stepire.mapservice.dto.WikipediaSummary;
import be.stepire.mapservice.model.StoryDate;
import be.stepire.mapservice.model.StorySource;
import be.stepire.mapservice.model.StreetStory;
import be.stepire.mapservice.repository.StoryDateRepository;
import be.stepire.mapservice.repository.StreetStoryRepository;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bewaart één straatverhaal met zijn dagen, in één transactie. Het opvragen bij Wikidata en
 * Wikipedia gebeurt vooraf, buiten de transactie: zo blijft de databank nooit wachten op internet.
 */
@Component
@RequiredArgsConstructor
public class StoryWriter {

  private final StreetStoryRepository storyRepository;
  private final StoryDateRepository dateRepository;
  private final Clock clock;

  /**
   * Bewaart een verhaal uit Wikidata (en Wikipedia).
   *
   * @param streetId de straat
   * @param info de naamgever
   * @param summary inleiding van Wikipedia, of null
   * @param source herkomst
   */
  @Transactional
  public void write(
      String streetId, NamesakeInfo info, WikipediaSummary summary, StorySource source) {
    StreetStory story = storyRepository.findByStreetId(streetId).orElseGet(StreetStory::new);
    story.setStreetId(streetId);
    story.setWikidataId(info.wikidataId());
    story.setTitle(trim(info.title(), 200));
    story.setDescription(trim(info.description(), 300));
    story.setText(summary == null ? null : summary.text());
    story.setWikipediaUrl(summary == null ? null : trim(summary.url(), 500));
    story.setSource(source);
    story.setFetchedAt(clock.instant());
    storyRepository.save(story);
    replaceDates(streetId, info.dates());
  }

  /**
   * Bewaart een verhaal met enkel een titel en tekst (zonder dagen).
   *
   * @param streetId de straat
   * @param title naar wie of wat de straat genoemd is
   * @param text uitleg, of null
   * @param source herkomst
   */
  @Transactional
  public void writeText(String streetId, String title, String text, StorySource source) {
    StreetStory story = storyRepository.findByStreetId(streetId).orElseGet(StreetStory::new);
    story.setStreetId(streetId);
    story.setWikidataId(null);
    story.setTitle(trim(title, 200));
    story.setDescription(null);
    story.setText(text);
    story.setWikipediaUrl(null);
    story.setSource(source);
    story.setFetchedAt(clock.instant());
    storyRepository.save(story);
    replaceDates(streetId, List.of());
  }

  private void replaceDates(String streetId, List<Anniversary> dates) {
    dateRepository.deleteByStreetId(streetId);
    for (Anniversary date : dates) {
      dateRepository.save(
          StoryDate.builder()
              .streetId(streetId)
              .kind(date.kind())
              .month(date.month())
              .day(date.day())
              .year(date.year())
              .build());
    }
  }

  private static String trim(String value, int max) {
    return value == null || value.length() <= max ? value : value.substring(0, max);
  }
}
