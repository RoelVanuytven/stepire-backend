package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.Anniversary;
import be.stepire.mapservice.dto.PendingSuggestionResponse;
import be.stepire.mapservice.dto.StoryDecisionNotice;
import be.stepire.mapservice.dto.StorySuggestionRequest;
import be.stepire.mapservice.dto.StorySuggestionResponse;
import be.stepire.mapservice.dto.StreetBirthday;
import be.stepire.mapservice.dto.StreetStoryResponse;
import be.stepire.mapservice.exception.StreetNotFoundException;
import be.stepire.mapservice.exception.SuggestionDecidedException;
import be.stepire.mapservice.exception.SuggestionExistsException;
import be.stepire.mapservice.exception.SuggestionNotFoundException;
import be.stepire.mapservice.mapper.StoryMapper;
import be.stepire.mapservice.model.StoryDate;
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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Straatverhalen voor de app (lezen en voorstellen) en voor de beheerder (goed- of afkeuren). */
@Service
@RequiredArgsConstructor
public class StoryService {

  private final StreetRepository streetRepository;
  private final StreetStoryRepository storyRepository;
  private final StoryDateRepository dateRepository;
  private final StorySuggestionRepository suggestionRepository;
  private final StreetAnniversaries anniversaries;
  private final StoryCalendar storyCalendar;
  private final StoryMapper storyMapper;
  private final OwnerClient ownerClient;
  private final StoryImporter storyImporter;
  private final StoryWriter storyWriter;
  private final StoryNotifier storyNotifier;
  private final Clock clock;

  /**
   * Het verhaal van een straat. Op slot zolang de speler er nog nooit punten haalde.
   *
   * @param playerId de speler
   * @param streetId de straat
   * @return het verhaal
   * @throws StreetNotFoundException als de straat niet bestaat
   */
  @Transactional(readOnly = true)
  public StreetStoryResponse getStory(String playerId, String streetId) {
    Street street =
        streetRepository.findByStreetId(streetId).orElseThrow(StreetNotFoundException::new);
    String suggestUrl = suggestUrl(street);
    Optional<StreetStory> story = storyRepository.findByStreetId(streetId);
    if (story.isEmpty()) {
      return storyMapper.none(street, suggestUrl);
    }
    List<StoryDate> dates = dateRepository.findByStreetIdOrderByMonthAscDayAsc(streetId);
    List<Anniversary> days = dates.stream().map(StreetAnniversaries::toAnniversary).toList();
    StreetBirthday birthday =
        storyCalendar.birthdayOn(story.get().getTitle(), days, anniversaries.today()).orElse(null);
    boolean known = ownerClient.knownStreets(playerId, List.of(streetId)).contains(streetId);
    return known
        ? storyMapper.unlocked(street, story.get(), dates, birthday, suggestUrl)
        : storyMapper.locked(street, story.get(), birthday, suggestUrl);
  }

  /**
   * Bewaart een voorstel. Eén open voorstel per speler per straat.
   *
   * @param playerId de speler
   * @param streetId de straat
   * @param request het voorstel
   * @return het bewaarde voorstel
   */
  @Transactional
  public StorySuggestionResponse suggest(
      String playerId, String streetId, StorySuggestionRequest request) {
    if (streetRepository.findByStreetId(streetId).isEmpty()) {
      throw new StreetNotFoundException();
    }
    if (suggestionRepository.existsByStreetIdAndPlayerIdAndStatus(
        streetId, playerId, SuggestionStatus.PENDING)) {
      throw new SuggestionExistsException();
    }
    StorySuggestion saved =
        suggestionRepository.save(
            StorySuggestion.builder()
                .streetId(streetId)
                .playerId(playerId)
                .namedAfter(request.namedAfter().strip())
                .wikidataId(blankToNull(request.wikidataId()))
                .note(blankToNull(request.note()))
                .status(SuggestionStatus.PENDING)
                .createdAt(clock.instant())
                .build());
    return new StorySuggestionResponse(
        saved.getId(), streetId, saved.getStatus(), saved.getCreatedAt());
  }

  /**
   * De voorstellen die op een beheerder wachten, de oudste eerst.
   *
   * @return de voorstellen
   */
  @Transactional(readOnly = true)
  public List<PendingSuggestionResponse> pending() {
    List<StorySuggestion> open =
        suggestionRepository.findByStatusOrderByCreatedAtAsc(SuggestionStatus.PENDING);
    Map<String, String> names =
        streetNames(open.stream().map(StorySuggestion::getStreetId).toList());
    return open.stream()
        .map(s ->
            new PendingSuggestionResponse(
                s.getId(),
                s.getStreetId(),
                names.get(s.getStreetId()),
                s.getPlayerId(),
                s.getNamedAfter(),
                s.getWikidataId(),
                s.getNote(),
                s.getCreatedAt()))
        .toList();
  }

  /**
   * Keurt een voorstel goed of af. Goedgekeurd wordt het het verhaal van de straat (met Wikidata
   * als er een id bij is); de speler krijgt een melding via de score-service.
   *
   * @param suggestionId het voorstel
   * @param approve goedkeuren of afkeuren
   */
  public void decide(long suggestionId, boolean approve) {
    StorySuggestion suggestion =
        suggestionRepository.findById(suggestionId).orElseThrow(SuggestionNotFoundException::new);
    if (suggestion.getStatus() != SuggestionStatus.PENDING) {
      throw new SuggestionDecidedException();
    }
    if (approve) {
      boolean fromWikidata =
          suggestion.getWikidataId() != null
              && storyImporter.storeFromWikidata(
                  suggestion.getStreetId(), suggestion.getWikidataId(), StorySource.VOORSTEL);
      if (!fromWikidata) {
        storyWriter.writeText(
            suggestion.getStreetId(),
            suggestion.getNamedAfter(),
            suggestion.getNote(),
            StorySource.VOORSTEL);
      }
    }
    suggestion.setStatus(approve ? SuggestionStatus.APPROVED : SuggestionStatus.REJECTED);
    suggestion.setDecidedAt(clock.instant());
    suggestionRepository.save(suggestion);
    String streetName =
        streetRepository.findByStreetId(suggestion.getStreetId()).map(Street::getName).orElse(null);
    storyNotifier.decided(
        suggestion.getPlayerId(),
        new StoryDecisionNotice(suggestion.getStreetId(), streetName, approve));
  }

  /**
   * Wist de voorstellen van een speler (account verwijderd). Goedgekeurde verhalen blijven.
   *
   * @param playerId de speler
   */
  @Transactional
  public void deleteSuggestionsOf(String playerId) {
    suggestionRepository.deleteByPlayerId(playerId);
  }

  private Map<String, String> streetNames(List<String> streetIds) {
    if (streetIds.isEmpty()) {
      return Map.of();
    }
    return streetRepository.findByStreetIdIn(streetIds).stream()
        .collect(Collectors.toMap(Street::getStreetId, Street::getName, (a, b) -> a));
  }

  /** MapComplete in het midden van de rechthoek rond de straat. */
  private static String suggestUrl(Street street) {
    return StoryMapper.mapCompleteUrl(
        (street.getMinLat() + street.getMaxLat()) / 2,
        (street.getMinLon() + street.getMaxLon()) / 2);
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value.strip();
  }
}
