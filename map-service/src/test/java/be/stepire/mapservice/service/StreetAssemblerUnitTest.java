package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import be.stepire.mapservice.TestFixtures;
import be.stepire.mapservice.dto.GeoPoint;
import be.stepire.mapservice.dto.MunicipalityData;
import be.stepire.mapservice.dto.RawWay;
import be.stepire.mapservice.dto.StreetDraft;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests van het samenvoegen van wegen tot straten (samen met het zoeken van de deelgemeente),
 * op het nagemaakte antwoord voor Testgem.
 */
class StreetAssemblerUnitTest {

  private final GeometryCalculator geometry = new GeometryCalculator();
  private final SlugMaker slugMaker = new SlugMaker();
  private final StreetAssembler assembler =
      new StreetAssembler(new DistrictLocator(geometry), geometry, slugMaker);

  private MunicipalityData data;
  private Map<String, StreetDraft> streets;

  @BeforeEach
  void assemble() {
    data =
        new OverpassParser(geometry, slugMaker)
            .parse(TestFixtures.TESTGEM, TestFixtures.overpassResponse());
    streets = assemble(data, Set.of());
  }

  private Map<String, StreetDraft> assemble(MunicipalityData input, Set<Long> claimed) {
    return assembler.assemble(input, claimed).stream()
        .collect(Collectors.toMap(StreetDraft::streetId, Function.identity()));
  }

  /** Testgem met enkel deze ene weg. */
  private MunicipalityData withOnly(RawWay way) {
    return new MunicipalityData(data.bounds(), data.boundary(), data.districts(), List.of(way));
  }

  @Test
  void testWaysWithSameNameInOneDistrictBecomeOneStreet() {
    StreetDraft street = streets.get("testgem-westdorp-kerkstraat");

    assertEquals("Kerkstraat", street.name());
    assertEquals("testgem-westdorp", street.districtId());
    assertEquals(2, street.lines().size());
    assertEquals(List.of(1L, 2L), street.osmIds());
  }

  @Test
  void testSameNameInOtherDistrictIsAnotherStreet() {
    StreetDraft street = streets.get("testgem-oostdorp-kerkstraat");

    assertEquals(1, street.lines().size());
    assertEquals(List.of(3L), street.osmIds());
  }

  @Test
  void testLengthIsSumOfAllPartsInMeters() {
    // Stuk 1: 0,01 graad lengte op 51,15 NB (ongeveer 698 m); stuk 2: 0,01 graad breedte
    // (1112 m) + 0,01 graad lengte (ongeveer 697 m).
    assertEquals(2507, streets.get("testgem-westdorp-kerkstraat").lengthMeters(), 6);
  }

  @Test
  void testBoundsCoverAllParts() {
    StreetDraft street = streets.get("testgem-westdorp-kerkstraat");

    assertEquals(5.02, street.bounds().minLon());
    assertEquals(51.15, street.bounds().minLat());
    assertEquals(5.04, street.bounds().maxLon());
    assertEquals(51.16, street.bounds().maxLat());
  }

  @Test
  void testWayCrossingDistrictBorderGoesToDistrictOfItsMiddle() {
    assertEquals("testgem-oostdorp", streets.get("testgem-oostdorp-molenweg").districtId());
  }

  @Test
  void testWayWhoseMiddleLiesInTheNeighbourIsLeftToTheNeighbour() {
    // Sint-Jozefslaan: 70 m in Testgem, 3,5 km in de buurgemeente. Vóór 0.17.0 telde het begin
    // mee en kwam de straat in beide gemeenten (fout Wezelhof).
    assertFalse(streets.keySet().stream().anyMatch(id -> id.contains("sint-jozefslaan")));
  }

  @Test
  void testWayOutsideEveryDistrictIsDropped() {
    assertEquals(3, streets.size());
    assertTrue(streets.keySet().stream().noneMatch(id -> id.contains("verre-baan")));
  }

  @Test
  void testWayClaimedByAnotherMunicipalityIsSkipped() {
    Map<String, StreetDraft> result = assemble(data, Set.of(3L));

    assertFalse(result.containsKey("testgem-oostdorp-kerkstraat"));
    assertTrue(result.containsKey("testgem-westdorp-kerkstraat"));
  }

  @Test
  void testWayExactlyOnTheBorderBelongsHere() {
    RawWay border =
        new RawWay(20, "Grensweg", List.of(new GeoPoint(5.05, 51.2), new GeoPoint(5.08, 51.2)));

    Map<String, StreetDraft> result = assemble(withOnly(border), Set.of());

    assertEquals(Set.of("testgem-westdorp-grensweg"), result.keySet());
  }

  @Test
  void testWayJustOverTheBorderBeyondToleranceIsDropped() {
    // 51,2003 NB = ±33 m ten noorden van de grens, meer dan de 5 m speling.
    RawWay outside =
        new RawWay(
            21, "Buitenweg", List.of(new GeoPoint(5.05, 51.2003), new GeoPoint(5.08, 51.2003)));

    assertTrue(assemble(withOnly(outside), Set.of()).isEmpty());
  }
}
