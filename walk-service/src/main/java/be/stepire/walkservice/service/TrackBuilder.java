package be.stepire.walkservice.service;

import be.stepire.walkservice.model.GpsPointValue;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.geo.Point;
import org.springframework.data.mongodb.core.geo.GeoJsonLineString;
import org.springframework.stereotype.Component;

/**
 * Maakt van de GPS-punten een GeoJSON-lijn voor de 2dsphere-index van MongoDB.
 *
 * <p>MongoDB weigert een lijn met twee keer na elkaar hetzelfde punt (een gsm die stilstaat geeft
 * dat vaak). Die dubbele punten laten we weg. Blijft er minder dan twee verschillende punten over,
 * dan is er geen lijn: dan geven we null terug.
 *
 * <p>Punten in de privacyzone van de speler ({@code hidden}) komen nooit in de lijn: ze tellen mee
 * voor afstand en punten, maar niemand ziet waar ze liggen.
 */
@Component
public class TrackBuilder {

  /**
   * Bouwt de lijn.
   *
   * @param points de GPS-punten in volgorde
   * @return de lijn met [lon, lat]-punten, of null
   */
  public GeoJsonLineString build(List<GpsPointValue> points) {
    List<Point> line = new ArrayList<>();
    for (GpsPointValue gps : points) {
      if (gps.hidden()) {
        continue;
      }
      Point point = new Point(gps.lon(), gps.lat());
      if (line.isEmpty() || !line.getLast().equals(point)) {
        line.add(point);
      }
    }
    return line.size() < 2 ? null : new GeoJsonLineString(line);
  }
}
