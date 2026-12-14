package be.stepire.scoreservice.service;

import be.stepire.scoreservice.dto.LocalProjection;
import be.stepire.scoreservice.dto.MapStreet;
import be.stepire.scoreservice.dto.ProjectedStreet;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/** Zet de lijnen van een straat om naar meters op een plat vlak. */
@Component
public class StreetProjector {

  /**
   * Zet een straat om.
   *
   * @param street de straat van de map-service
   * @param projection het vlak
   * @return de straat in meter, met haar stukjes lijn en rechthoek
   */
  public ProjectedStreet project(MapStreet street, LocalProjection projection) {
    List<double[]> segments = new ArrayList<>();
    double minX = Double.MAX_VALUE;
    double minY = Double.MAX_VALUE;
    double maxX = -Double.MAX_VALUE;
    double maxY = -Double.MAX_VALUE;
    for (List<List<Double>> line : street.lines()) {
      for (int i = 1; i < line.size(); i++) {
        double x1 = projection.x(line.get(i - 1).get(0));
        double y1 = projection.y(line.get(i - 1).get(1));
        double x2 = projection.x(line.get(i).get(0));
        double y2 = projection.y(line.get(i).get(1));
        segments.add(new double[] {x1, y1, x2, y2});
        minX = Math.min(minX, Math.min(x1, x2));
        minY = Math.min(minY, Math.min(y1, y2));
        maxX = Math.max(maxX, Math.max(x1, x2));
        maxY = Math.max(maxY, Math.max(y1, y2));
      }
    }
    return new ProjectedStreet(street, segments, minX, minY, maxX, maxY);
  }
}
