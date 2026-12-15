package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.DistrictArea;
import be.stepire.mapservice.dto.GeoPoint;
import be.stepire.mapservice.dto.MunicipalityData;
import be.stepire.mapservice.dto.RawWay;
import be.stepire.mapservice.dto.StreetDraft;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Maakt straten van losse stukken weg.
 *
 * <p>In OpenStreetMap is één straat meestal in meerdere stukken getekend (bij elk kruispunt of elke
 * wijziging van het wegdek een nieuw stuk). Voor het spel is een straat: alle stukken met dezelfde
 * naam binnen één deelgemeente. De Kerkstraat in Balen en die in Olmen zijn dus twee straten.
 *
 * <p>Grensregel (sinds 0.17.0): Overpass geeft ook wegen die net over de gemeentegrens lopen. Een
 * weg hoort enkel bij deze gemeente als het punt halverwege de weg erin ligt (of op minder dan
 * {@value #BORDER_TOLERANCE_METERS} m van de grens, voor wegen die precies op de grens liggen) en
 * geen andere gemeente hem al heeft. Zo staat elke weg maar in één gemeente.
 */
@Component
@RequiredArgsConstructor
public class StreetAssembler {

  private final DistrictLocator districtLocator;
  private final GeometryCalculator geometry;
  private final SlugMaker slugMaker;

  /** Een weg die zo dicht bij de grens ligt, telt als "op de grens" (wie eerst komt). */
  static final double BORDER_TOLERANCE_METERS = 5;

  /**
   * Voegt de wegen van een gemeente samen tot straten, volgens de grensregel.
   *
   * @param data grens, deelgemeenten en wegen van de gemeente
   * @param claimedElsewhere OSM-id's van wegen die al bij een andere gemeente horen
   * @return de straten, in de volgorde waarin ze voor het eerst voorkwamen
   */
  public List<StreetDraft> assemble(MunicipalityData data, Set<Long> claimedElsewhere) {
    Map<String, List<RawWay>> waysPerStreet = new LinkedHashMap<>();
    Map<String, DistrictArea> districtPerStreet = new LinkedHashMap<>();
    for (RawWay way : data.ways()) {
      if (claimedElsewhere.contains(way.osmId())) {
        continue;
      }
      GeoPoint middle = geometry.halfwayPoint(way.points());
      if (!belongsTo(data.boundary(), middle)) {
        continue;
      }
      DistrictArea district = districtLocator.locateOrNearest(way, data.districts(), middle);
      String streetId = district.districtId() + "-" + slugMaker.slug(way.name());
      waysPerStreet.computeIfAbsent(streetId, key -> new ArrayList<>()).add(way);
      districtPerStreet.putIfAbsent(streetId, district);
    }
    List<StreetDraft> streets = new ArrayList<>();
    waysPerStreet.forEach((streetId, parts) ->
        streets.add(toDraft(streetId, districtPerStreet.get(streetId), parts)));
    return streets;
  }

  private boolean belongsTo(List<List<GeoPoint>> boundary, GeoPoint middle) {
    return geometry.contains(boundary, middle)
        || geometry.distanceToLinesMeters(boundary, middle) <= BORDER_TOLERANCE_METERS;
  }

  private StreetDraft toDraft(String streetId, DistrictArea district, List<RawWay> parts) {
    List<List<GeoPoint>> lines = parts.stream().map(RawWay::points).toList();
    double length = lines.stream().mapToDouble(geometry::lengthMeters).sum();
    return new StreetDraft(
        streetId,
        district.districtId(),
        parts.getFirst().name(),
        (int) Math.round(length),
        lines,
        geometry.bounds(lines),
        parts.stream().map(RawWay::osmId).toList());
  }
}
