package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.mapservice.dto.StoryDecisionNotice;
import be.stepire.mapservice.dto.StorySuggestionRequest;
import be.stepire.mapservice.dto.StreetStoryResponse;
import be.stepire.mapservice.exception.StreetNotFoundException;
import be.stepire.mapservice.exception.SuggestionDecidedException;
import be.stepire.mapservice.exception.SuggestionExistsException;
import be.stepire.mapservice.mapper.StoryMapper;
import be.stepire.mapservice.model.District;
import be.stepire.mapservice.model.StoryDate;
import be.stepire.mapservice.model.StoryDateKind;
import be.stepire.mapservice.model.StorySource;
import be.stepire.mapservice.model.StorySuggestion;
import be.stepire.mapservice.model.Street;
import be.stepire.mapservice.model.StreetStory;
import be.stepire.mapservice.model.SuggestionStatus;
import be.stepire.mapservice.repository.StoryDateRepository;
import be.stepire.mapservice.repository.StorySuggestionRepository;
import be.stepire.mapservice.repository.StreetRepository;
import be.stepire.mapservice.repository.StreetStoryRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests van de straatverhalen: lezen, op slot, voorstellen, beslissen en jubilea. */
@ExtendWith(MockitoExtension.class)
class StoryServiceUnitTest {

  /** 15 december 2026, 10 uur in België. */
  private static final Instant NOW = Instant.parse("2026-12-15T09:00:00Z");

  @Mock private StreetRepository streetRepository;
  @Mock private StreetStoryRepository storyRepository;
  @Mock private StoryDateRepository dateRepository;
  @Mock private StorySuggestionRepository suggestionRepository;
  @Mock private OwnerClient ownerClient;
  @Mock private StoryImporter storyImporter;
  @Mock private StoryWriter storyWriter;
  @Mock private StoryNotifier storyNotifier;

  private StoryService service;
  private final Street street =
      Street.builder()
          .streetId("testgem-west-coutereelstraat")
          .name("Coutereelstraat")
          .district(District.builder().id("testgem-west").municipalityId("testgem").build())
          .minLat(51.0)
          .maxLat(51.2)
          .minLon(5.0)
          .maxLon(5.2)
          .build();

  @BeforeEach
  void setUp() {
    Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    StoryCalendar calendar = new StoryCalendar();
    service =
        new StoryService(
            streetRepository,
            storyRepository,
            dateRepository,
            suggestionRepository,
            new StreetAnniversaries(storyRepository, dateRepository, calendar, clock),
            calendar,
            new StoryMapper(),
            ownerClient,
            storyImporter,
            storyWriter,
            storyNotifier,
            clock);
  }

  @Test
  void testUnknownStreetIsNotFound() {
    when(streetRepository.findByStreetId("x")).thenReturn(Optional.empty());

    assertThrows(StreetNotFoundException.class, () -> service.getStory("p", "x"));
  }

  @Test
  void testStreetWithoutStoryGivesNoneWithMapCompleteLink() {
    when(streetRepository.findByStreetId(street.getStreetId())).thenReturn(Optional.of(street));
    when(storyRepository.findByStreetId(street.getStreetId())).thenReturn(Optional.empty());

    StreetStoryResponse response = service.getStory("p", street.getStreetId());

    assertEquals(StoryMapper.NONE, response.status());
    assertEquals(
        "https://mapcomplete.org/etymology?z=18&lat=51.10000&lon=5.10000", response.suggestUrl());
  }

  @Test
  void testStoryIsLockedUntilThePlayerWalkedTheStreetButShowsTheBirthday() {
    givenStoryBornToday();
    when(ownerClient.knownStreets("p", List.of(street.getStreetId()))).thenReturn(Set.of());

    StreetStoryResponse response = service.getStory("p", street.getStreetId());

    assertEquals(StoryMapper.LOCKED, response.status());
    assertEquals("Pieter Coutereel", response.title());
    assertNull(response.text());
    assertEquals(List.of(), response.dates());
    assertEquals(5, response.birthday().multiplier());
    assertEquals(200, response.birthday().years());
  }

  @Test
  void testWalkedStreetUnlocksTextAndDates() {
    givenStoryBornToday();
    when(ownerClient.knownStreets("p", List.of(street.getStreetId())))
        .thenReturn(Set.of(street.getStreetId()));

    StreetStoryResponse response = service.getStory("p", street.getStreetId());

    assertEquals(StoryMapper.UNLOCKED, response.status());
    assertEquals("Inleiding", response.text());
    assertEquals("geboren op 15 december 1826", response.dates().getFirst().label());
  }

  @Test
  void testSecondOpenSuggestionIsRefused() {
    when(streetRepository.findByStreetId(street.getStreetId())).thenReturn(Optional.of(street));
    when(suggestionRepository.existsByStreetIdAndPlayerIdAndStatus(
            street.getStreetId(), "p", SuggestionStatus.PENDING))
        .thenReturn(true);

    assertThrows(
        SuggestionExistsException.class,
        () ->
            service.suggest(
                "p", street.getStreetId(), new StorySuggestionRequest("Pieter", null, null)));
  }

  @Test
  void testSuggestionIsSavedAsPendingWithBlankFieldsAsNull() {
    when(streetRepository.findByStreetId(street.getStreetId())).thenReturn(Optional.of(street));
    when(suggestionRepository.save(any()))
        .thenAnswer(call -> {
          StorySuggestion saved = call.getArgument(0);
          saved.setId(7L);
          return saved;
        });

    var response =
        service.suggest("p", street.getStreetId(), new StorySuggestionRequest(" Pieter ", " ", ""));

    assertEquals(7L, response.suggestionId());
    assertEquals(SuggestionStatus.PENDING, response.status());
  }

  @Test
  void testApproveWithoutWikidataStoresTextAndNotifiesScoreService() {
    StorySuggestion suggestion = pending(null);
    when(suggestionRepository.findById(3L)).thenReturn(Optional.of(suggestion));
    when(streetRepository.findByStreetId(street.getStreetId())).thenReturn(Optional.of(street));

    service.decide(3L, true);

    verify(storyWriter)
        .writeText(street.getStreetId(), "Pieter Coutereel", "Dichter", StorySource.VOORSTEL);
    verify(storyNotifier)
        .decided("p", new StoryDecisionNotice(street.getStreetId(), "Coutereelstraat", true));
    assertEquals(SuggestionStatus.APPROVED, suggestion.getStatus());
  }

  @Test
  void testApproveWithWikidataUsesWikidataAndRejectStoresNothing() {
    when(suggestionRepository.findById(3L)).thenReturn(Optional.of(pending("Q5")));
    when(storyImporter.storeFromWikidata(street.getStreetId(), "Q5", StorySource.VOORSTEL))
        .thenReturn(true);
    service.decide(3L, true);
    verify(storyWriter, never()).writeText(any(), any(), any(), any());

    StorySuggestion other = pending(null);
    when(suggestionRepository.findById(4L)).thenReturn(Optional.of(other));
    service.decide(4L, false);
    assertEquals(SuggestionStatus.REJECTED, other.getStatus());
    assertThrows(SuggestionDecidedException.class, () -> service.decide(4L, true));
  }

  private void givenStoryBornToday() {
    when(streetRepository.findByStreetId(street.getStreetId())).thenReturn(Optional.of(street));
    when(storyRepository.findByStreetId(street.getStreetId())).thenReturn(Optional.of(story()));
    when(dateRepository.findByStreetIdOrderByMonthAscDayAsc(street.getStreetId()))
        .thenReturn(
            List.of(
                StoryDate.builder()
                    .streetId(street.getStreetId())
                    .kind(StoryDateKind.GEBOORTE)
                    .month(12)
                    .day(15)
                    .year(1826)
                    .build()));
  }

  private StreetStory story() {
    return StreetStory.builder()
        .streetId(street.getStreetId())
        .title("Pieter Coutereel")
        .text("Inleiding")
        .source(StorySource.OPENSTREETMAP)
        .fetchedAt(NOW)
        .build();
  }

  private StorySuggestion pending(String wikidataId) {
    return StorySuggestion.builder()
        .id(3L)
        .streetId(street.getStreetId())
        .playerId("p")
        .namedAfter("Pieter Coutereel")
        .wikidataId(wikidataId)
        .note("Dichter")
        .status(SuggestionStatus.PENDING)
        .createdAt(NOW)
        .build();
  }
}
