package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.GeoPoint;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Schrijft de lijnen van een straat als JSON: {@code [[[lon,lat],[lon,lat]],[[lon,lat],...]]}.
 *
 * <p>Vijf cijfers na de komma is ongeveer één meter: nauwkeurig genoeg voor de kaart en de helft
 * kleiner dan de volle precisie.
 */
@Component
public class GeometryCodec {

  /**
   * Zet lijnen om naar JSON.
   *
   * @param lines de lijnen van een straat
   * @return de JSON-tekst
   */
  public String encode(List<List<GeoPoint>> lines) {
    StringBuilder json = new StringBuilder("[");
    for (int l = 0; l < lines.size(); l++) {
      json.append(l == 0 ? "[" : ",[");
      List<GeoPoint> line = lines.get(l);
      for (int p = 0; p < line.size(); p++) {
        GeoPoint point = line.get(p);
        json.append(p == 0 ? "" : ",")
            .append(String.format(Locale.ROOT, "[%.5f,%.5f]", point.lon(), point.lat()));
      }
      json.append("]");
    }
    return json.append("]").toString();
  }
}
