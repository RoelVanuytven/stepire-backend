package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.CleanTrack;
import be.stepire.scoreservice.dto.LocalProjection;
import be.stepire.scoreservice.dto.MapStreet;
import be.stepire.scoreservice.dto.ProjectedStreet;
import be.stepire.scoreservice.dto.ScoreWalkRequest;
import be.stepire.scoreservice.dto.ScoreWalkResponse;
import be.stepire.scoreservice.dto.StreetWalk;
import be.stepire.scoreservice.dto.TrackSegment;
import be.stepire.scoreservice.model.ScoredWalk;
import be.stepire.scoreservice.repository.ScoredWalkRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/**
 * Berekent de punten van een wandeling, van ruwe GPS-punten tot punten per straat.
 *
 * <ol>
 *   <li>Al geteld? Dan het bewaarde resultaat teruggeven (nooit dubbel tellen).
 *   <li>Het spoor opschonen ({@link TrackCleaner}).
 *   <li>De straten in de buurt ophalen ({@link MapClient}) en omzetten naar meter.
 *   <li>Meters per straat ({@link StreetMatcher}) en welk deel bewandeld is ({@link
 *       CoverageCalculator}).
 *   <li>Punten en eigenaars wegschrijven ({@link ScoreWriter}).
 * </ol>
 */
@Service
@RequiredArgsConstructor
public class WalkScoringService {

  private final ScoredWalkRepository scoredWalkRepository;
  private final TrackCleaner trackCleaner;
  private final MapClient mapClient;
  private final StreetProjector streetProjector;
  private final StreetMatcher streetMatcher;
  private final CoverageCalculator coverageCalculator;
  private final ScoreWriter scoreWriter;
  private final JsonMapper jsonMapper;

  /**
   * Berekent (of herhaalt) het resultaat van een wandeling.
   *
   * @param request de wandeling
   * @return de afstand die meetelt, de punten en de straten
   */
  public ScoreWalkResponse score(ScoreWalkRequest request) {
    Optional<ScoredWalk> earlier = scoredWalkRepository.findById(request.walkId());
    if (earlier.isPresent()) {
      return jsonMapper.readValue(earlier.get().getResultJson(), ScoreWalkResponse.class);
    }
    CleanTrack track = trackCleaner.clean(request.points());
    if (track.segments().isEmpty()) {
      return scoreWriter.write(request, 0, List.of());
    }
    LocalProjection projection = projectionAround(track.segments());
    List<ProjectedStreet> streets =
        mapClient.streetsAround(track.segments()).stream()
            .map(street -> streetProjector.project(street, projection))
            .toList();
    Map<String, Double> walked = streetMatcher.walkedMeters(track.segments(), streets, projection);
    List<double[]> trackInMeters = inMeters(track.segments(), projection);
    List<StreetWalk> streetWalks = new ArrayList<>();
    for (ProjectedStreet street : streets) {
      MapStreet mapStreet = street.street();
      Double meters = walked.get(mapStreet.streetId());
      if (meters != null) {
        double coverage = coverageCalculator.coverage(street, trackInMeters);
        streetWalks.add(new StreetWalk(mapStreet, meters, coverage));
      }
    }
    return scoreWriter.write(request, track.distanceMeters(), streetWalks);
  }

  private LocalProjection projectionAround(List<TrackSegment> segments) {
    TrackSegment first = segments.getFirst();
    return new LocalProjection(first.from().lat(), first.from().lon());
  }

  private List<double[]> inMeters(List<TrackSegment> segments, LocalProjection projection) {
    return segments.stream()
        .map(s ->
            new double[] {
              projection.x(s.from().lon()),
              projection.y(s.from().lat()),
              projection.x(s.to().lon()),
              projection.y(s.to().lat())
            })
        .toList();
  }
}
