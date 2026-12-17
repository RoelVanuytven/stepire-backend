package be.stepire.walkservice.mapper;

import be.stepire.walkservice.dto.GpsPointRequest;
import be.stepire.walkservice.dto.PointsBreakdownResponse;
import be.stepire.walkservice.dto.WalkResponse;
import be.stepire.walkservice.dto.WalkStreetResponse;
import be.stepire.walkservice.model.GpsPointValue;
import be.stepire.walkservice.model.PointsBreakdownValue;
import be.stepire.walkservice.model.Walk;
import be.stepire.walkservice.model.WalkStreet;
import java.util.List;
import org.springframework.data.geo.Point;
import org.springframework.stereotype.Component;

/** Zet wandelingen en GPS-punten om tussen entity en DTO. */
@Component
public class WalkMapper {

  /**
   * Zet een wandeling om voor de app.
   *
   * @param walk de wandeling
   * @param withTrack true om het spoor mee te sturen (detail), false voor de lijst
   * @return de wandeling voor de app
   */
  public WalkResponse toResponse(Walk walk, boolean withTrack) {
    return WalkResponse.builder()
        .walkId(walk.getWalkId())
        .name(walk.getName())
        .note(walk.getNote())
        .startedAt(walk.getStartedAt())
        .endedAt(walk.getEndedAt())
        .status(walk.getStatus().name())
        .distanceMeters(walk.getDistanceMeters())
        .points(walk.getTotalPoints())
        .weatherBonus(walk.getWeatherBonus())
        .streets(walk.getStreets() == null ? List.of() : toStreetResponses(walk.getStreets()))
        .breakdown(toBreakdownResponse(walk.getBreakdown()))
        .groupSize(walk.getGroupSize())
        .track(withTrack ? trackOf(walk) : null)
        .build();
  }

  /**
   * Zet de punten uit een verzoek om naar de vorm in de databank.
   *
   * @param points de punten uit het verzoek
   * @return de punten om te bewaren
   */
  public List<GpsPointValue> toValues(List<GpsPointRequest> points) {
    return points.stream()
        .map(p ->
            new GpsPointValue(
                p.lat(), p.lon(), p.time(), p.accuracyMeters(), Boolean.TRUE.equals(p.hidden())))
        .toList();
  }

  /**
   * Zet de bewaarde punten terug om (om ze naar de score-service te sturen).
   *
   * @param points de bewaarde punten
   * @return de punten
   */
  public List<GpsPointRequest> toRequests(List<GpsPointValue> points) {
    return points.stream()
        .map(p -> new GpsPointRequest(p.lat(), p.lon(), p.time(), p.accuracyMeters()))
        .toList();
  }

  /**
   * Zet de straten uit het resultaat om naar de vorm in de databank.
   *
   * @param streets de straten van de score-service
   * @return de straten om te bewaren
   */
  public List<WalkStreet> toStreets(List<WalkStreetResponse> streets) {
    return streets.stream()
        .map(s ->
            new WalkStreet(s.streetId(), s.name(), s.points(), s.conquered(), s.coveragePercent()))
        .toList();
  }

  private List<WalkStreetResponse> toStreetResponses(List<WalkStreet> streets) {
    return streets.stream()
        .map(s ->
            new WalkStreetResponse(
                s.streetId(), s.name(), s.points(), s.conquered(), s.coveragePercent()))
        .toList();
  }

  /**
   * Zet de opbouw van de score-service om naar de bewaarde vorm.
   *
   * @param breakdown de opbouw (mag null zijn)
   * @return de bewaarde vorm of null
   */
  public PointsBreakdownValue toBreakdown(PointsBreakdownResponse breakdown) {
    return breakdown == null
        ? null
        : new PointsBreakdownValue(
            breakdown.basePoints(),
            breakdown.fullStreetPoints(),
            breakdown.discoveryPoints(),
            breakdown.weatherPoints(),
            breakdown.treasurePoints(),
            breakdown.groupPoints(),
            breakdown.goldenPoints(),
            breakdown.birthdayPoints());
  }

  private PointsBreakdownResponse toBreakdownResponse(PointsBreakdownValue value) {
    return value == null
        ? null
        : new PointsBreakdownResponse(
            value.basePoints(),
            value.fullStreetPoints(),
            value.discoveryPoints(),
            value.weatherPoints(),
            value.treasurePoints(),
            value.groupPoints(),
            value.goldenPoints(),
            value.birthdayPoints());
  }

  private List<List<Double>> trackOf(Walk walk) {
    if (walk.getTrack() == null) {
      return List.of();
    }
    return walk.getTrack().getCoordinates().stream()
        .map((Point point) -> List.of(point.getX(), point.getY()))
        .toList();
  }
}
