package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.GeoPoint;
import be.stepire.mapservice.dto.LoopInstruction;
import be.stepire.mapservice.dto.StreetValue;
import be.stepire.mapservice.dto.TurnType;
import be.stepire.mapservice.service.StreetGraph.Edge;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Maakt van een lus de instructies voor de gesproken route in de app: START, een instructie bij
 * elke nieuwe straat en bij elk kruispunt waar je niet rechtdoor gaat, en FINISH. De richting komt
 * uit de hoek tussen de laatste ±20 m vóór en de eerste ±20 m na het punt, zodat kleine knikjes in
 * de kaart niet tellen. Twee afslagen binnen 15 m worden één (een kruispunt met twee punten in de
 * kaart). Rechtdoor in dezelfde straat (ook over een grens van een deelgemeente) zeggen we niet.
 */
public final class TurnInstructions {

  /** Over zoveel meter meten we de richting vóór en na een punt. */
  static final double WINDOW = 20;

  /** Afslagen die dichter bij elkaar liggen, worden één. */
  static final double MERGE = 15;

  private static final double METERS_PER_DEGREE = 111_320;

  private TurnInstructions() {}

  /**
   * De instructies van een lus.
   *
   * @param graph het stratennet
   * @param route de bogen van de lus, in volgorde (begin = einde)
   * @param values de straten (voor hun naam)
   * @return START, de afslagen en FINISH; leeg als de route leeg is
   */
  public static List<LoopInstruction> of(
      StreetGraph graph, List<Edge> route, Map<String, StreetValue> values) {
    if (route.isEmpty()) {
      return List.of();
    }
    List<LoopInstruction> out = new ArrayList<>();
    out.add(make(0, TurnType.START, name(values, route.get(0)), graph.point(route.get(0).from())));
    double at = 0;
    double lastAt = 0;
    int last = -1;
    for (int i = 0; i + 1 < route.size(); i++) {
      Edge in = route.get(i);
      Edge next = route.get(i + 1);
      at += in.meters();
      boolean newStreet = !in.streetId().equals(next.streetId());
      if (!newStreet && graph.degree(in.to()) < 3) {
        continue;
      }
      boolean merge = last >= 0 && at - lastAt < MERGE;
      int from = merge ? last : i;
      TurnType turn = classify(angle(graph, route, from, i));
      boolean sameName = name(values, route.get(from)).equals(name(values, next));
      if (turn == TurnType.STRAIGHT && sameName) {
        if (merge) {
          out.remove(out.size() - 1);
          last = -1;
        }
        continue;
      }
      if (merge) {
        out.set(
            out.size() - 1,
            make(lastAt, turn, name(values, next), graph.point(route.get(last).to())));
      } else {
        out.add(make(at, turn, name(values, next), graph.point(in.to())));
        last = i;
        lastAt = at;
      }
    }
    at += route.get(route.size() - 1).meters();
    out.add(make(at, TurnType.FINISH, "", graph.point(route.get(route.size() - 1).to())));
    return List.copyOf(out);
  }

  /**
   * Soort afslag bij een hoek.
   *
   * @param degrees hoek in graden, -180 tot 180 (positief = rechts)
   * @return de soort
   */
  static TurnType classify(double degrees) {
    double size = Math.abs(degrees);
    if (size < 25) {
      return TurnType.STRAIGHT;
    }
    if (size < 60) {
      return degrees > 0 ? TurnType.SLIGHT_RIGHT : TurnType.SLIGHT_LEFT;
    }
    if (size < 150) {
      return degrees > 0 ? TurnType.RIGHT : TurnType.LEFT;
    }
    return TurnType.U_TURN;
  }

  /**
   * Hoek tussen de richting vóór het einde van boog {@code from} en na het einde van {@code to}.
   */
  private static double angle(StreetGraph graph, List<Edge> route, int from, int to) {
    GeoPoint corner = graph.point(route.get(from).to());
    GeoPoint before = corner;
    double meters = 0;
    for (int k = from; k >= 0 && meters < WINDOW; k--) {
      before = graph.point(route.get(k).from());
      meters += route.get(k).meters();
    }
    GeoPoint exit = graph.point(route.get(to).to());
    GeoPoint after = exit;
    meters = 0;
    for (int k = to + 1; k < route.size() && meters < WINDOW; k++) {
      after = graph.point(route.get(k).to());
      meters += route.get(k).meters();
    }
    double turn = bearing(exit, after) - bearing(before, corner);
    while (turn > 180) {
      turn -= 360;
    }
    while (turn <= -180) {
      turn += 360;
    }
    return turn;
  }

  /** Richting van a naar b in graden (0 = noord, 90 = oost). */
  private static double bearing(GeoPoint a, GeoPoint b) {
    double cos = Math.cos(Math.toRadians((a.lat() + b.lat()) / 2));
    double dx = (b.lon() - a.lon()) * cos * METERS_PER_DEGREE;
    double dy = (b.lat() - a.lat()) * METERS_PER_DEGREE;
    return Math.toDegrees(Math.atan2(dx, dy));
  }

  private static String name(Map<String, StreetValue> values, Edge edge) {
    StreetValue value = values.get(edge.streetId());
    return value == null ? "" : value.name();
  }

  private static LoopInstruction make(
      double atMeters, TurnType turn, String streetName, GeoPoint point) {
    return new LoopInstruction(
        (int) Math.round(atMeters), turn, streetName, List.of(point.lon(), point.lat()));
  }
}
