package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.GeoPoint;
import be.stepire.mapservice.dto.LoopResponse;
import be.stepire.mapservice.dto.OwnerInfo;
import be.stepire.mapservice.dto.PlannedLoop;
import be.stepire.mapservice.dto.StreetLines;
import be.stepire.mapservice.dto.StreetValue;
import be.stepire.mapservice.exception.InvalidLoopRequestException;
import be.stepire.mapservice.model.Street;
import be.stepire.mapservice.repository.StreetRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Lussen voorstellen rond de speler: haalt de straten rond de start, hun eigenaars en welke de
 * speler al kent, en laat de {@link LoopPlanner} rekenen. Op punten probeert de {@link
 * LoopSelector} enkele lengtes en kiest de lussen.
 */
@Service
@RequiredArgsConstructor
public class LoopService {

  /** Standaardlengte als de app niets meegeeft. */
  static final double DEFAULT_KM = 4;

  private static final double METERS_PER_DEGREE = 111_320;

  private final StreetRepository streetRepository;
  private final OwnerClient ownerClient;
  private final LoopPlanner loopPlanner;
  private final LoopSelector loopSelector;
  private final JsonMapper jsonMapper;

  /**
   * Hoogstens 3 lussen rond een plaats: op lengte ({@code km}) of op punten ({@code minPoints}).
   *
   * @param playerId de speler (voor nieuw en eigen straten)
   * @param lat breedtegraad van de start
   * @param lon lengtegraad van de start
   * @param km gewenste lengte in km (0,5 tot 15; leeg = 4)
   * @param minPoints minstens zoveel verwachte punten (10 tot 3000), in plaats van km
   * @return de lussen, de beste eerst (leeg als er geen straten in de buurt liggen)
   */
  @Transactional(readOnly = true)
  public List<LoopResponse> plan(
      String playerId, Double lat, Double lon, Double km, Integer minPoints) {
    if (lat == null || lon == null || Math.abs(lat) > 90 || Math.abs(lon) > 180) {
      throw new InvalidLoopRequestException();
    }
    GeoPoint start = new GeoPoint(lon, lat);
    if (minPoints != null) {
      if (km != null
          || minPoints < LoopSelector.MIN_POINTS
          || minPoints > LoopSelector.MAX_POINTS) {
        throw new InvalidLoopRequestException();
      }
      List<Double> lengths = loopSelector.lengthsFor(minPoints);
      Area area = area(playerId, start, lengths.getLast());
      List<PlannedLoop> candidates = new ArrayList<>();
      for (double target : lengths) {
        candidates.addAll(loopPlanner.plan(area.graph(), start, target, area.values()));
      }
      return responses(loopSelector.forPoints(candidates, minPoints));
    }
    double target = (km == null ? DEFAULT_KM : km) * 1000;
    if (target < LoopSelector.MIN_METERS || target > LoopSelector.MAX_METERS) {
      throw new InvalidLoopRequestException();
    }
    Area area = area(playerId, start, target);
    return responses(loopPlanner.plan(area.graph(), start, target, area.values()));
  }

  /** Het stratennet rond de start, groot genoeg voor een lus van {@code targetMeters}. */
  private Area area(String playerId, GeoPoint start, double targetMeters) {
    double reach = targetMeters / 2.4 + 300;
    double dLat = reach / METERS_PER_DEGREE;
    double dLon = reach / (METERS_PER_DEGREE * Math.cos(Math.toRadians(start.lat())));
    List<Street> streets =
        streetRepository.findInBounds(
            start.lon() - dLon, start.lat() - dLat, start.lon() + dLon, start.lat() + dLat);
    List<String> ids = streets.stream().map(Street::getStreetId).toList();
    Map<String, OwnerInfo> owners = ownerClient.owners(ids);
    Set<String> known = ownerClient.knownStreets(playerId, ids);
    List<StreetLines> lines = new ArrayList<>();
    Map<String, StreetValue> values = new HashMap<>();
    for (Street street : streets) {
      lines.add(
          new StreetLines(
              street.getStreetId(),
              street.getName(),
              street.getLengthMeters(),
              decode(street.getGeometry())));
      OwnerInfo owner = owners.get(street.getStreetId());
      values.put(
          street.getStreetId(),
          new StreetValue(
              street.getName(),
              street.getLengthMeters(),
              !known.contains(street.getStreetId()),
              owner != null && playerId.equals(owner.playerId())));
    }
    return new Area(StreetGraph.of(lines), values);
  }

  private List<LoopResponse> responses(List<PlannedLoop> loops) {
    List<LoopResponse> responses = new ArrayList<>();
    for (int i = 0; i < loops.size(); i++) {
      PlannedLoop loop = loops.get(i);
      responses.add(
          new LoopResponse(
              i + 1,
              loop.lengthMeters(),
              loop.expectedPoints(),
              loop.newStreets(),
              loop.conquerableStreets(),
              loop.streetNames(),
              loop.line().stream().map(p -> List.of(p.lon(), p.lat())).toList(),
              loop.instructions()));
    }
    return responses;
  }

  private List<List<GeoPoint>> decode(String geometry) {
    double[][][] raw = jsonMapper.readValue(geometry, double[][][].class);
    List<List<GeoPoint>> lines = new ArrayList<>();
    for (double[][] line : raw) {
      List<GeoPoint> points = new ArrayList<>();
      for (double[] point : line) {
        points.add(new GeoPoint(point[0], point[1]));
      }
      lines.add(points);
    }
    return lines;
  }

  /** Het stratennet en wat elke straat waard is. */
  private record Area(StreetGraph graph, Map<String, StreetValue> values) {}
}
