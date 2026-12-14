package be.stepire.mapservice.service;

import be.stepire.mapservice.dto.DistrictArea;
import be.stepire.mapservice.dto.GeoPoint;
import be.stepire.mapservice.dto.RawWay;
import be.stepire.mapservice.dto.StreetDraft;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Maakt straten van losse stukken weg.
 *
 * <p>In OpenStreetMap is één straat meestal in meerdere stukken getekend (bij elk kruispunt of elke
 * wijziging van het wegdek een nieuw stuk). Voor het spel is een straat: alle stukken met dezelfde
 * naam binnen één deelgemeente. De Kerkstraat in Balen en die in Olmen zijn dus twee straten.
 */
@Component
@RequiredArgsConstructor
public class StreetAssembler {

  private final DistrictLocator districtLocator;
  private final GeometryCalculator geometry;
  private final SlugMaker slugMaker;

  /**
   * Voegt de wegen samen tot straten.
   *
   * @param districts de deelgemeenten van de gemeente
   * @param ways alle stukken weg met een naam
   * @return de straten, in de volgorde waarin ze voor het eerst voorkwamen
   */
  public List<StreetDraft> assemble(List<DistrictArea> districts, List<RawWay> ways) {
    Map<String, List<RawWay>> waysPerStreet = new LinkedHashMap<>();
    Map<String, DistrictArea> districtPerStreet = new LinkedHashMap<>();
    for (RawWay way : ways) {
      districtLocator
          .locate(way, districts)
          .ifPresent(district -> {
            String streetId = district.districtId() + "-" + slugMaker.slug(way.name());
            waysPerStreet.computeIfAbsent(streetId, key -> new ArrayList<>()).add(way);
            districtPerStreet.putIfAbsent(streetId, district);
          });
    }
    List<StreetDraft> streets = new ArrayList<>();
    waysPerStreet.forEach((streetId, parts) ->
        streets.add(toDraft(streetId, districtPerStreet.get(streetId), parts)));
    return streets;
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
