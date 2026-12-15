package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.mapservice.config.MunicipalitySeed;
import be.stepire.mapservice.dto.EtymologyTag;
import be.stepire.mapservice.dto.NamesakeInfo;
import be.stepire.mapservice.dto.OverpassElement;
import be.stepire.mapservice.dto.OverpassResponse;
import be.stepire.mapservice.model.StorySource;
import be.stepire.mapservice.model.Street;
import be.stepire.mapservice.model.StreetStory;
import be.stepire.mapservice.repository.StreetRepository;
import be.stepire.mapservice.repository.StreetStoryRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests van het inlezen van straatverhalen uit OpenStreetMap en Wikidata. */
@ExtendWith(MockitoExtension.class)
class StoryImporterUnitTest {

  private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");
  private static final MunicipalitySeed SEED =
      new MunicipalitySeed("testgem", "Testgem", "99999", "Antwerpen");

  @Mock private OverpassClient overpassClient;
  @Mock private StreetRepository streetRepository;
  @Mock private StreetStoryRepository storyRepository;
  @Mock private StoryWriter storyWriter;
  @Mock private WikiClient wikiClient;

  private StoryImporter importer;

  @BeforeEach
  void setUp() {
    importer =
        new StoryImporter(
            overpassClient,
            streetRepository,
            storyRepository,
            storyWriter,
            wikiClient,
            Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void testWaysAreLinkedToStreetsAndWikidataWinsOverText() {
    List<Street> streets = List.of(street("s1", "10,11"), street("s2", "20"));
    List<OverpassElement> ways =
        List.of(
            way(10, Map.of("name:etymology", "een dichter")),
            way(11, Map.of("name:etymology:wikidata", "Q42;Q43")),
            way(20, Map.of("name:etymology:wikidata", "geen-id")),
            way(99, Map.of("name:etymology:wikidata", "Q7")));

    Map<String, EtymologyTag> tags = StoryImporter.tagsPerStreet(streets, ways);

    assertEquals(1, tags.size());
    assertEquals("Q42", tags.get("s1").wikidataId());
  }

  @Test
  void testFirstWikidataId() {
    assertEquals("Q1", StoryImporter.firstWikidataId(" Q1 ; Q2"));
    assertNull(StoryImporter.firstWikidataId("Q0"));
    assertNull(StoryImporter.firstWikidataId(null));
  }

  @Test
  void testImportSkipsApprovedSuggestionsAndFreshStoriesAndAsksWikidataOncePerItem() {
    when(overpassClient.fetchEtymology("99999"))
        .thenReturn(
            new OverpassResponse(
                List.of(
                    way(1, Map.of("name:etymology:wikidata", "Q5")),
                    way(2, Map.of("name:etymology:wikidata", "Q5")),
                    way(3, Map.of("name:etymology:wikidata", "Q6")),
                    way(4, Map.of("name:etymology:wikidata", "Q7")),
                    way(5, Map.of("name:etymology", "de oude kapel"))),
                null));
    when(streetRepository.findByMunicipality("testgem"))
        .thenReturn(
            List.of(
                street("a", "1"),
                street("b", "2"),
                street("c", "3"),
                street("d", "4"),
                street("e", "5")));
    when(storyRepository.findByStreetId(any())).thenReturn(Optional.empty());
    when(storyRepository.findByStreetId("c"))
        .thenReturn(Optional.of(story("Q6", StorySource.VOORSTEL, NOW)));
    when(storyRepository.findByStreetId("d"))
        .thenReturn(
            Optional.of(story("Q7", StorySource.OPENSTREETMAP, NOW.minus(Duration.ofDays(2)))));
    NamesakeInfo info = new NamesakeInfo("Q5", "Naamgever", null, null, null, List.of(), List.of());
    when(wikiClient.namesake("Q5")).thenReturn(Optional.of(info));
    when(wikiClient.summary(null, null)).thenReturn(Optional.empty());

    int saved = importer.importMunicipality(SEED);

    assertEquals(3, saved);
    verify(wikiClient, times(1)).namesake("Q5");
    verify(wikiClient, never()).namesake("Q6");
    verify(wikiClient, never()).namesake("Q7");
    verify(storyWriter).write(eq("a"), eq(info), eq(null), eq(StorySource.OPENSTREETMAP));
    verify(storyWriter).write(eq("b"), eq(info), eq(null), eq(StorySource.OPENSTREETMAP));
    verify(storyWriter).writeText("e", "de oude kapel", null, StorySource.OPENSTREETMAP);
  }

  private static Street street(String id, String osmIds) {
    return Street.builder().streetId(id).name(id).osmIds(osmIds).build();
  }

  private static OverpassElement way(long id, Map<String, String> tags) {
    return new OverpassElement("way", id, tags, null, null);
  }

  private static StreetStory story(String wikidataId, StorySource source, Instant fetchedAt) {
    return StreetStory.builder()
        .wikidataId(wikidataId)
        .title("t")
        .source(source)
        .fetchedAt(fetchedAt)
        .build();
  }
}
