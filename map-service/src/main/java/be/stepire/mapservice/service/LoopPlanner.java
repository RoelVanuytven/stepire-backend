package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.GeoPoint;
import be.stepire.mapservice.dto.PlannedLoop;
import be.stepire.mapservice.dto.StreetValue;
import be.stepire.mapservice.service.StreetGraph.Edge;
import be.stepire.mapservice.service.StreetGraph.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.stereotype.Component;

/**
 * De lusplanner (eigen algoritme, geen externe dienst). Voor 8 richtingen (om de 45°) maken we een
 * driehoek: van de start naar een punt op ±1/3,6 van de gewenste lengte, dan 60° verder en terug.
 * Elk stuk is de kortste weg door het stratennet; wegen die al gebruikt zijn, wegen 5x zwaarder,
 * zodat de lus liefst niet dezelfde weg terugkeert. De lussen krijgen een verwachte score met de
 * gewone spelregels (1 punt per 10 m, +25% bij 90% van een straat, x2 voor een nieuwe straat); de
 * beste 3 blijven over. Elke lus krijgt ook de afslagen voor de gesproken route ({@link
 * TurnInstructions}).
 */
@Component
public class LoopPlanner {

  /** Aantal richtingen die we proberen. */
  static final int DIRECTIONS = 8;

  /** Zoveel lussen geven we terug. */
  static final int BEST = 3;

  private static final double PENALTY = 4;
  private static final double DETOUR = 3.6;
  private static final double METERS_PER_DEGREE = 111_320;

  /**
   * Plant lussen.
   *
   * @param graph het stratennet rond de start
   * @param start waar je vertrekt
   * @param targetMeters gewenste lengte
   * @param values wat elke straat waard is
   * @return hoogstens 3 lussen, de beste eerst
   */
  public List<PlannedLoop> plan(
      StreetGraph graph, GeoPoint start, double targetMeters, Map<String, StreetValue> values) {
    int origin = graph.nearest(start);
    if (origin < 0) {
      return List.of();
    }
    double radius = targetMeters / DETOUR;
    List<PlannedLoop> loops = new ArrayList<>();
    Set<String> seen = new HashSet<>();
    for (int k = 0; k < DIRECTIONS; k++) {
      double bearing = k * 360.0 / DIRECTIONS;
      int a = graph.nearest(move(graph.point(origin), bearing, radius));
      int b = graph.nearest(move(graph.point(origin), bearing + 60, radius));
      List<Edge> route = route(graph, List.of(origin, a, b, origin));
      if (route == null || route.isEmpty()) {
        continue;
      }
      PlannedLoop loop = score(graph, origin, route, values);
      String key = new TreeSet<>(loop.streetNames()) + "/" + loop.lengthMeters() / 100;
      if (seen.add(key)) {
        loops.add(loop);
      }
    }
    List<PlannedLoop> fitting =
        loops.stream()
            .filter(loop ->
                loop.lengthMeters() >= targetMeters * 0.5
                    && loop.lengthMeters() <= targetMeters * 1.7)
            .toList();
    return (fitting.isEmpty() ? loops : fitting)
        .stream()
            .sorted(
                Comparator.comparingInt(PlannedLoop::expectedPoints)
                    .reversed()
                    .thenComparingDouble(loop -> Math.abs(loop.lengthMeters() - targetMeters)))
            .limit(BEST)
            .toList();
  }

  private List<Edge> route(StreetGraph graph, List<Integer> stops) {
    Map<Long, Integer> used = new HashMap<>();
    List<Edge> route = new ArrayList<>();
    for (int i = 0; i + 1 < stops.size(); i++) {
      Path part = graph.shortest(stops.get(i), stops.get(i + 1), used, PENALTY);
      if (part == null) {
        return null;
      }
      for (Edge edge : part.edges()) {
        used.merge(edge.key(), 1, Integer::sum);
      }
      route.addAll(part.edges());
    }
    return route;
  }

  private PlannedLoop score(
      StreetGraph graph, int origin, List<Edge> route, Map<String, StreetValue> values) {
    Map<String, Double> meters = new LinkedHashMap<>();
    List<GeoPoint> line = new ArrayList<>(List.of(graph.point(origin)));
    double length = 0;
    for (Edge edge : route) {
      meters.merge(edge.streetId(), edge.meters(), Double::sum);
      line.add(graph.point(edge.to()));
      length += edge.meters();
    }
    int points = 0;
    int fresh = 0;
    int conquerable = 0;
    List<String> names = new ArrayList<>();
    for (Map.Entry<String, Double> walked : meters.entrySet()) {
      StreetValue value = values.get(walked.getKey());
      if (value == null) {
        continue;
      }
      points += expectedPoints(walked.getValue(), value);
      fresh += value.isNew() ? 1 : 0;
      conquerable += value.isMine() ? 0 : 1;
      if (names.size() < 8 && !names.contains(value.name())) {
        names.add(value.name());
      }
    }
    return new PlannedLoop(
        (int) Math.round(length),
        points,
        fresh,
        conquerable,
        List.copyOf(names),
        line,
        TurnInstructions.of(graph, route, values));
  }

  /**
   * Verwachte punten in één straat, met de gewone spelregels.
   *
   * @param walkedMeters meters in de straat
   * @param value de straat
   * @return punten
   */
  static int expectedPoints(double walkedMeters, StreetValue value) {
    double counted = Math.min(walkedMeters, 2.0 * value.lengthMeters());
    double points = Math.floor(counted / 10);
    if (value.lengthMeters() > 0 && walkedMeters >= 0.9 * value.lengthMeters()) {
      points *= 1.25;
    }
    if (value.isNew()) {
      points *= 2;
    }
    return (int) Math.floor(points);
  }

  private static GeoPoint move(GeoPoint from, double bearingDegrees, double meters) {
    double rad = Math.toRadians(bearingDegrees);
    double dLat = meters * Math.cos(rad) / METERS_PER_DEGREE;
    double dLon =
        meters * Math.sin(rad) / (METERS_PER_DEGREE * Math.cos(Math.toRadians(from.lat())));
    return new GeoPoint(from.lon() + dLon, from.lat() + dLat);
  }
}
