package be.stepire.walkservice.service;

import be.stepire.walkservice.dto.PresenceResponse;
import be.stepire.walkservice.dto.WalkRequest;
import be.stepire.walkservice.dto.WalkResponse;
import be.stepire.walkservice.dto.WalkUpdateRequest;
import be.stepire.walkservice.exception.WalkNotFoundException;
import be.stepire.walkservice.mapper.WalkMapper;
import be.stepire.walkservice.model.GpsPointValue;
import be.stepire.walkservice.model.Walk;
import be.stepire.walkservice.repository.WalkRepository;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/**
 * Alles rond de eigen wandelingen: bewaren, opzoeken, aanpassen en verwijderen. Een speler ziet en
 * wijzigt enkel zijn eigen wandelingen. Bij het bewaren vragen we eerst de weerbonus, daarna de
 * punten.
 */
@Service
@RequiredArgsConstructor
public class WalkService {

  private final WalkRepository walkRepository;
  private final WalkMapper walkMapper;
  private final WalkValidator walkValidator;
  private final WalkNamer walkNamer;
  private final TrackBuilder trackBuilder;
  private final WalkScorer walkScorer;
  private final WeatherClient weatherClient;
  private final GroupClient groupClient;
  private final Clock clock;

  /**
   * Bewaart een nieuwe wandeling en laat de punten berekenen.
   *
   * <p>Stuurt de app dezelfde wandeling een tweede keer (zelfde speler en zelfde begin, bv. omdat
   * het eerste antwoord niet meer aankwam), dan komt de al bewaarde wandeling terug: zo staat ze
   * nooit dubbel in de lijst en tellen haar punten maar één keer.
   *
   * @param playerId de speler (uit de header van de gateway)
   * @param request de wandeling
   * @return de bewaarde wandeling, met spoor
   */
  public WalkResponse create(String playerId, WalkRequest request) {
    walkValidator.validate(request.startedAt(), request.endedAt());
    Optional<Walk> existing =
        walkRepository.findFirstByPlayerIdAndStartedAt(playerId, request.startedAt());
    if (existing.isPresent()) {
      return walkMapper.toResponse(existing.get(), true);
    }
    List<GpsPointValue> points = walkMapper.toValues(request.points());
    Walk walk =
        Walk.builder()
            .walkId(UUID.randomUUID().toString())
            .playerId(playerId)
            .name(walkNamer.nameFor(request.name(), request.startedAt()))
            .startedAt(request.startedAt())
            .endedAt(request.endedAt())
            .points(points)
            .weatherBonus(weatherClient.bonusFor(points, request.startedAt(), request.endedAt()))
            .streets(List.of())
            .createdAt(clock.instant())
            .build();
    walk.setTrack(trackBuilder.build(walk.getPoints()));
    if (request.groupWalkId() != null && !request.groupWalkId().isBlank()) {
      PresenceResponse presence = groupClient.presence(request.groupWalkId(), playerId);
      walk.setGroupWalkId(request.groupWalkId());
      walk.setGroupSize(presence.presentCount());
      walk.setGroupMultiplier(presence.multiplier() > 1 ? presence.multiplier() : null);
    }
    walkScorer.tryScore(walk);
    return walkMapper.toResponse(walkRepository.save(walk), true);
  }

  /**
   * De eigen wandelingen, eventueel gefilterd op naam.
   *
   * @param playerId de speler
   * @param query zoektekst, of leeg voor alles
   * @param sort "date" (nieuwste eerst) of "points" (meeste punten eerst)
   * @return de wandelingen, zonder spoor
   */
  public List<WalkResponse> list(String playerId, String query, String sort) {
    Sort order = sortOf(sort);
    List<Walk> walks =
        query == null || query.isBlank()
            ? walkRepository.findByPlayerId(playerId, order)
            : walkRepository.findByPlayerIdAndNameContainingIgnoreCase(
                playerId, query.trim(), order);
    return walks.stream().map(walk -> walkMapper.toResponse(walk, false)).toList();
  }

  /**
   * Eén eigen wandeling.
   *
   * @param playerId de speler
   * @param walkId sleutel van de wandeling
   * @return de wandeling, met spoor
   * @throws WalkNotFoundException als ze niet bestaat of van iemand anders is
   */
  public WalkResponse get(String playerId, String walkId) {
    return walkMapper.toResponse(find(playerId, walkId), true);
  }

  /**
   * Past naam en notitie aan.
   *
   * @param playerId de speler
   * @param walkId sleutel van de wandeling
   * @param request nieuwe naam en notitie
   * @return de aangepaste wandeling, met spoor
   */
  public WalkResponse update(String playerId, String walkId, WalkUpdateRequest request) {
    Walk walk = find(playerId, walkId);
    walk.setName(request.name().trim());
    walk.setNote(request.note() == null || request.note().isBlank() ? null : request.note().trim());
    return walkMapper.toResponse(walkRepository.save(walk), true);
  }

  /**
   * Verwijdert een eigen wandeling. De punten blijven: de straten zijn veroverd.
   *
   * @param playerId de speler
   * @param walkId sleutel van de wandeling
   */
  public void delete(String playerId, String walkId) {
    walkRepository.delete(find(playerId, walkId));
  }

  /**
   * Wist alle wandelingen van een speler (zijn account is verwijderd).
   *
   * @param playerId de speler
   */
  public void deleteAllOf(String playerId) {
    walkRepository.deleteByPlayerId(playerId);
  }

  private Walk find(String playerId, String walkId) {
    return walkRepository
        .findByWalkIdAndPlayerId(walkId, playerId)
        .orElseThrow(WalkNotFoundException::new);
  }

  private Sort sortOf(String sort) {
    Sort newestFirst = Sort.by(Sort.Direction.DESC, "startedAt");
    if ("points".equals(sort)) {
      return Sort.by(Sort.Direction.DESC, "totalPoints").and(newestFirst);
    }
    return newestFirst;
  }
}
