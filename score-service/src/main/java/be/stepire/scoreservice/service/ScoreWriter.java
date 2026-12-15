package be.stepire.scoreservice.service;

import be.stepire.scoreservice.config.ScoreRules;
import be.stepire.scoreservice.dto.PointsBreakdown;
import be.stepire.scoreservice.dto.RankingArea;
import be.stepire.scoreservice.dto.RankingsChangedEvent;
import be.stepire.scoreservice.dto.ScoreWalkRequest;
import be.stepire.scoreservice.dto.ScoreWalkResponse;
import be.stepire.scoreservice.dto.StreetArea;
import be.stepire.scoreservice.dto.StreetPoints;
import be.stepire.scoreservice.dto.StreetResultResponse;
import be.stepire.scoreservice.dto.StreetWalk;
import be.stepire.scoreservice.model.ScoredWalk;
import be.stepire.scoreservice.model.StreetScore;
import be.stepire.scoreservice.repository.ScoredWalkRepository;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Schrijft de punten van één wandeling weg: per straat de punten, het budget van vandaag en de
 * nieuwe eigenaar. Alles in één transactie: lukt één straat niet, dan telt niets.
 *
 * <p>Daarna meldt hij welke gebieden gewijzigd zijn ({@link RankingsChangedEvent}); de {@link
 * RankingIndexer} werkt hun rankings in Redis bij zodra de transactie bewaard is.
 */
@Service
@RequiredArgsConstructor
public class ScoreWriter {

  private final StreetScoreRepository scoreRepository;
  private final ScoredWalkRepository scoredWalkRepository;
  private final PointsCalculator pointsCalculator;
  private final OwnershipService ownershipService;
  private final ScoreRules rules;
  private final JsonMapper jsonMapper;
  private final Clock clock;
  private final ApplicationEventPublisher events;
  private final ActivityRecorder activityRecorder;
  private final StreetBonuses streetBonuses;
  private final StatsRecorder statsRecorder;
  private final GameEventService gameEvents;

  /**
   * Telt de punten en bewaart het resultaat.
   *
   * @param request de wandeling
   * @param distanceMeters afstand die meetelt
   * @param streetWalks wat de wandeling in elke straat deed
   * @return het resultaat
   */
  @Transactional
  public ScoreWalkResponse write(
      ScoreWalkRequest request, double distanceMeters, List<StreetWalk> streetWalks) {
    LocalDate day = request.startedAt().atZone(rules.zone()).toLocalDate();
    List<StreetResultResponse> results = new ArrayList<>();
    Set<RankingArea> changedAreas = new LinkedHashSet<>();
    PointsBreakdown breakdown = PointsBreakdown.NONE;
    int countedMeters = 0;
    for (StreetWalk walk : streetWalks) {
      Optional<StreetPoints> points = writeStreet(request, day, walk, results);
      if (points.isPresent()) {
        breakdown = breakdown.plus(points.get().breakdown());
        countedMeters += points.get().countedMeters();
        changedAreas.addAll(StreetArea.of(walk.street()).rankingAreas());
      }
    }
    results.sort(Comparator.comparingInt(StreetResultResponse::points).reversed());
    int total = results.stream().mapToInt(StreetResultResponse::points).sum();
    activityRecorder.record(request.playerId(), day, countedMeters, total);
    recordStats(request, results);
    ScoreWalkResponse response =
        new ScoreWalkResponse((int) Math.round(distanceMeters), total, results, breakdown);
    scoredWalkRepository.save(
        ScoredWalk.builder()
            .walkId(request.walkId())
            .playerId(request.playerId())
            .resultJson(jsonMapper.writeValueAsString(response))
            .scoredAt(clock.instant())
            .build());
    if (!changedAreas.isEmpty()) {
      events.publishEvent(new RankingsChangedEvent(changedAreas));
    }
    return response;
  }

  private Optional<StreetPoints> writeStreet(
      ScoreWalkRequest request,
      LocalDate day,
      StreetWalk walk,
      List<StreetResultResponse> results) {
    String streetId = walk.street().streetId();
    int length = walk.street().lengthMeters();
    StreetScore score =
        scoreRepository.findByPlayerIdAndStreetId(request.playerId(), streetId).orElse(null);
    boolean firstTime = score == null;
    int metersToday = score != null && day.equals(score.getPassDate()) ? score.getMetersToday() : 0;
    StreetPoints points =
        pointsCalculator.calculate(
            walk.walkedMeters(),
            length,
            walk.coverage(),
            firstTime,
            metersToday,
            rules.multiplierFor(request.weatherBonus()),
            request.groupMultiplierOrOne());
    if (points.points() == 0) {
      return Optional.empty();
    }
    points = streetBonuses.apply(request.playerId(), day, walk.street(), points);
    Optional<String> ownerBefore = ownershipService.ownerOf(streetId);
    if (score == null) {
      score = StreetScore.builder().playerId(request.playerId()).streetId(streetId).build();
    }
    score.setPoints(score.getPoints() + points.points());
    score.setReachedAt(request.endedAt());
    score.setPassDate(day);
    score.setMetersToday(metersToday + points.countedMeters());
    score.setLengthMeters(length);
    score.setStreetName(walk.street().name());
    score.setDistrictId(walk.street().districtId());
    score.setMunicipalityId(walk.street().municipalityId());
    if (walk.street().provinceId() != null) {
      score.setProvinceId(walk.street().provinceId());
    }
    scoreRepository.save(score);
    Optional<String> ownerAfter =
        ownershipService.recompute(StreetArea.of(walk.street()), clock.instant());
    boolean conquered =
        !ownerBefore.equals(Optional.of(request.playerId()))
            && ownerAfter.equals(Optional.of(request.playerId()));
    if (conquered && ownerBefore.isPresent()) {
      gameEvents.streetLost(ownerBefore.get(), request.playerId(), streetId, walk.street().name());
    }
    int coveragePercent = (int) Math.round(Math.min(1.0, walk.coverage()) * 100);
    results.add(
        new StreetResultResponse(
            streetId, walk.street().name(), points.points(), conquered, coveragePercent));
    return Optional.of(points);
  }

  private void recordStats(ScoreWalkRequest request, List<StreetResultResponse> results) {
    if (results.isEmpty()) {
      return;
    }
    String weather = request.weatherBonus() == null ? "NONE" : request.weatherBonus();
    long full =
        results.stream()
            .filter(r -> r.coveragePercent() != null && r.coveragePercent() >= 90)
            .count();
    boolean group = request.groupMultiplierOrOne() > 1;
    statsRecorder.update(
        request.playerId(),
        stats -> {
          stats.setRainWalks(stats.getRainWalks() + ("RAIN".equals(weather) ? 1 : 0));
          stats.setFrostWalks(stats.getFrostWalks() + ("FROST".equals(weather) ? 1 : 0));
          stats.setGroupWalks(stats.getGroupWalks() + (group ? 1 : 0));
          stats.setFullStreets(stats.getFullStreets() + (int) full);
        });
  }
}
