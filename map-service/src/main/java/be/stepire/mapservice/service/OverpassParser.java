package be.stepire.mapservice.service;

import be.stepire.mapservice.config.MunicipalitySeed;
import be.stepire.mapservice.dto.DistrictArea;
import be.stepire.mapservice.dto.GeoBounds;
import be.stepire.mapservice.dto.GeoPoint;
import be.stepire.mapservice.dto.MunicipalityData;
import be.stepire.mapservice.dto.OverpassElement;
import be.stepire.mapservice.dto.OverpassMember;
import be.stepire.mapservice.dto.OverpassPoint;
import be.stepire.mapservice.dto.OverpassResponse;
import be.stepire.mapservice.dto.RawWay;
import be.stepire.mapservice.exception.OverpassUnavailableException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Zet het antwoord van Overpass om naar onze eigen vorm: de grens van de gemeente, haar
 * deelgemeenten en alle stukken weg met een naam.
 */
@Component
@RequiredArgsConstructor
public class OverpassParser {

  private static final String MUNICIPALITY_LEVEL = "8";
  private static final String DISTRICT_LEVEL = "9";

  private final GeometryCalculator geometry;
  private final SlugMaker slugMaker;

  /**
   * Ontleedt het antwoord voor één gemeente.
   *
   * @param seed de gemeente uit de instellingen
   * @param response het antwoord van Overpass
   * @return grens, deelgemeenten en wegen
   * @throws OverpassUnavailableException als de gemeentegrens ontbreekt
   */
  public MunicipalityData parse(MunicipalitySeed seed, OverpassResponse response) {
    List<List<GeoPoint>> boundary =
        response.elements().stream()
            .filter(element -> isBoundary(element, MUNICIPALITY_LEVEL))
            .findFirst()
            .map(this::boundaryOf)
            .orElseThrow(() ->
                new OverpassUnavailableException(
                    "De grens van " + seed.name() + " zit niet in het antwoord"));
    if (boundary.isEmpty()) {
      throw new OverpassUnavailableException("De grens van " + seed.name() + " is leeg");
    }
    GeoBounds bounds = geometry.bounds(boundary);
    List<DistrictArea> districts = districtsOf(seed, response, boundary);
    List<RawWay> ways =
        response.elements().stream().map(this::toWay).filter(Objects::nonNull).toList();
    return new MunicipalityData(bounds, boundary, districts, ways);
  }

  /**
   * De deelgemeenten waarvan het midden binnen de gemeente ligt. Vinden we er geen, dan is de
   * gemeente zelf haar enige deelgemeente.
   */
  private List<DistrictArea> districtsOf(
      MunicipalitySeed seed, OverpassResponse response, List<List<GeoPoint>> municipalityBoundary) {
    List<DistrictArea> districts = new ArrayList<>();
    for (OverpassElement element : response.elements()) {
      String name = element.tag("name");
      if (!isBoundary(element, DISTRICT_LEVEL) || name == null) {
        continue;
      }
      List<List<GeoPoint>> boundary = boundaryOf(element);
      if (boundary.isEmpty()) {
        continue;
      }
      GeoPoint center = geometry.bounds(boundary).center();
      String districtId = seed.id() + "-" + slugMaker.slug(name);
      boolean isNew = districts.stream().noneMatch(d -> d.districtId().equals(districtId));
      if (isNew && geometry.contains(municipalityBoundary, center)) {
        districts.add(new DistrictArea(districtId, name, boundary));
      }
    }
    if (districts.isEmpty()) {
      String districtId = seed.id() + "-" + slugMaker.slug(seed.name());
      districts.add(new DistrictArea(districtId, seed.name(), municipalityBoundary));
    }
    return districts;
  }

  private boolean isBoundary(OverpassElement element, String level) {
    return "relation".equals(element.type())
        && "administrative".equals(element.tag("boundary"))
        && level.equals(element.tag("admin_level"));
  }

  /** De stukken grens van een relatie: alle leden die een lijn zijn. */
  private List<List<GeoPoint>> boundaryOf(OverpassElement relation) {
    if (relation.members() == null) {
      return List.of();
    }
    return relation.members().stream()
        .filter(member -> "way".equals(member.type()))
        .map(OverpassMember::geometry)
        .map(this::toPoints)
        .filter(points -> points.size() >= 2)
        .toList();
  }

  /** Een weg met een naam en minstens twee punten; anders null. */
  private RawWay toWay(OverpassElement element) {
    String name = element.tag("name");
    if (!"way".equals(element.type()) || name == null || name.isBlank()) {
      return null;
    }
    List<GeoPoint> points = toPoints(element.geometry());
    return points.size() < 2 ? null : new RawWay(element.id(), name.trim(), points);
  }

  private List<GeoPoint> toPoints(List<OverpassPoint> geometryPoints) {
    if (geometryPoints == null) {
      return List.of();
    }
    return geometryPoints.stream()
        .filter(Objects::nonNull)
        .map(point -> new GeoPoint(point.lon(), point.lat()))
        .toList();
  }
}
