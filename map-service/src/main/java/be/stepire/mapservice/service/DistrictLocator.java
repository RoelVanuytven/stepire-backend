package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.DistrictArea;
import be.stepire.mapservice.dto.GeoPoint;
import be.stepire.mapservice.dto.RawWay;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Zoekt in welke deelgemeente een stuk weg ligt.
 *
 * <p>We kijken eerst naar het middelste punt van de weg. Ligt dat in geen enkele deelgemeente (de
 * weg steekt net over de grens), dan proberen we het begin en het einde. Een weg die nergens in
 * past, ligt buiten het speelgebied en doet niet mee.
 */
@Component
@RequiredArgsConstructor
public class DistrictLocator {

  private final GeometryCalculator geometry;

  /**
   * Zoekt de deelgemeente van een weg.
   *
   * @param way het stuk weg
   * @param districts de deelgemeenten van de gemeente
   * @return de deelgemeente, of leeg als de weg buiten alle deelgemeenten ligt
   */
  public Optional<DistrictArea> locate(RawWay way, List<DistrictArea> districts) {
    List<GeoPoint> points = way.points();
    List<GeoPoint> candidates =
        List.of(points.get(points.size() / 2), points.getFirst(), points.getLast());
    for (GeoPoint candidate : candidates) {
      for (DistrictArea district : districts) {
        if (geometry.contains(district.boundary(), candidate)) {
          return Optional.of(district);
        }
      }
    }
    return Optional.empty();
  }
}
