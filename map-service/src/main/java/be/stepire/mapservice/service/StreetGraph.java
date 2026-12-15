package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.GeoPoint;
import be.stepire.mapservice.dto.StreetLines;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Het stratennet als graaf: elk punt van een straat is een knoop, elk stukje tussen twee punten een
 * boog met zijn lengte en straat. Straten die een punt delen (een kruispunt), zijn zo verbonden.
 * Punten op 5 cijfers na de komma (±1 m) gelden als hetzelfde punt.
 */
public final class StreetGraph {

  private static final double METERS_PER_DEGREE = 111_320;

  private final List<GeoPoint> nodes = new ArrayList<>();
  private final List<List<Edge>> edges = new ArrayList<>();
  private final Map<String, Integer> index = new HashMap<>();

  /** Een boog van de graaf. */
  public record Edge(int from, int to, double meters, String streetId) {

    /**
     * Sleutel die voor beide richtingen dezelfde is.
     *
     * @return de sleutel
     */
    public long key() {
      long low = Math.min(from, to);
      long high = Math.max(from, to);
      return (low << 32) | high;
    }
  }

  /** Een weg door de graaf: de knopen en de bogen ertussen. */
  public record Path(List<Integer> nodes, List<Edge> edges) {}

  /**
   * Bouwt de graaf van een lijst straten.
   *
   * @param streets de straten
   * @return de graaf
   */
  public static StreetGraph of(List<StreetLines> streets) {
    StreetGraph graph = new StreetGraph();
    for (StreetLines street : streets) {
      for (List<GeoPoint> line : street.lines()) {
        for (int i = 0; i + 1 < line.size(); i++) {
          int a = graph.node(line.get(i));
          int b = graph.node(line.get(i + 1));
          if (a != b) {
            double meters = distance(line.get(i), line.get(i + 1));
            graph.edges.get(a).add(new Edge(a, b, meters, street.streetId()));
            graph.edges.get(b).add(new Edge(b, a, meters, street.streetId()));
          }
        }
      }
    }
    return graph;
  }

  /**
   * Aantal knopen.
   *
   * @return aantal
   */
  public int size() {
    return nodes.size();
  }

  /**
   * Een knoop.
   *
   * @param node nummer
   * @return het punt
   */
  public GeoPoint point(int node) {
    return nodes.get(node);
  }

  /**
   * Aantal bogen aan een knoop: 2 = gewoon een punt in een straat, 3 of meer = een kruispunt.
   *
   * @param node nummer
   * @return aantal bogen
   */
  public int degree(int node) {
    return edges.get(node).size();
  }

  /**
   * De knoop die het dichtst bij een punt ligt.
   *
   * @param point het punt
   * @return nummer van de knoop, of -1 bij een lege graaf
   */
  public int nearest(GeoPoint point) {
    int best = -1;
    double bestMeters = Double.MAX_VALUE;
    for (int i = 0; i < nodes.size(); i++) {
      if (edges.get(i).isEmpty()) {
        continue;
      }
      double meters = distance(point, nodes.get(i));
      if (meters < bestMeters) {
        bestMeters = meters;
        best = i;
      }
    }
    return best;
  }

  /**
   * De kortste weg (Dijkstra). Bogen die al gebruikt zijn, wegen zwaarder, zodat een lus liever
   * niet dezelfde weg terug neemt.
   *
   * @param from start
   * @param to doel
   * @param used hoe vaak elke boog al gebruikt is ({@link Edge#key()})
   * @param penalty extra gewicht per keer dat een boog al gebruikt is (bv. 4 = 5x zo zwaar)
   * @return de weg, of null als er geen is
   */
  public Path shortest(int from, int to, Map<Long, Integer> used, double penalty) {
    double[] cost = new double[nodes.size()];
    Arrays.fill(cost, Double.MAX_VALUE);
    Edge[] via = new Edge[nodes.size()];
    PriorityQueue<double[]> queue = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
    cost[from] = 0;
    queue.add(new double[] {0, from});
    while (!queue.isEmpty()) {
      double[] head = queue.poll();
      int node = (int) head[1];
      if (head[0] > cost[node]) {
        continue;
      }
      if (node == to) {
        break;
      }
      for (Edge edge : edges.get(node)) {
        double weight = edge.meters() * (1 + penalty * used.getOrDefault(edge.key(), 0));
        double next = cost[node] + weight;
        if (next < cost[edge.to()]) {
          cost[edge.to()] = next;
          via[edge.to()] = edge;
          queue.add(new double[] {next, edge.to()});
        }
      }
    }
    if (from != to && via[to] == null) {
      return null;
    }
    List<Edge> path = new ArrayList<>();
    List<Integer> visited = new ArrayList<>();
    for (int node = to; node != from; node = via[node].from()) {
      path.add(via[node]);
      visited.add(node);
    }
    visited.add(from);
    Collections.reverse(path);
    Collections.reverse(visited);
    return new Path(visited, path);
  }

  /**
   * Afstand in meter tussen twee punten (vlakke benadering, goed op enkele km).
   *
   * @param a eerste punt
   * @param b tweede punt
   * @return meters
   */
  public static double distance(GeoPoint a, GeoPoint b) {
    double cos = Math.cos(Math.toRadians((a.lat() + b.lat()) / 2));
    double dx = (b.lon() - a.lon()) * cos * METERS_PER_DEGREE;
    double dy = (b.lat() - a.lat()) * METERS_PER_DEGREE;
    return Math.hypot(dx, dy);
  }

  private int node(GeoPoint point) {
    String key = String.format(Locale.ROOT, "%.5f,%.5f", point.lon(), point.lat());
    Integer existing = index.get(key);
    if (existing != null) {
      return existing;
    }
    nodes.add(point);
    edges.add(new ArrayList<>());
    index.put(key, nodes.size() - 1);
    return nodes.size() - 1;
  }
}
