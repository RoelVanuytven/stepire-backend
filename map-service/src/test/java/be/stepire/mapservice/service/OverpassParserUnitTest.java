package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import be.stepire.mapservice.TestFixtures;
import be.stepire.mapservice.dto.DistrictArea;
import be.stepire.mapservice.dto.MunicipalityData;
import be.stepire.mapservice.dto.OverpassElement;
import be.stepire.mapservice.dto.OverpassResponse;
import be.stepire.mapservice.dto.RawWay;
import be.stepire.mapservice.exception.OverpassUnavailableException;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests van het ontleden van een antwoord van Overpass. */
class OverpassParserUnitTest {

  private final OverpassParser parser =
      new OverpassParser(new GeometryCalculator(), new SlugMaker());

  @Test
  void testParseFindsDistrictsInsideMunicipalityOnly() {
    MunicipalityData data = parser.parse(TestFixtures.TESTGEM, TestFixtures.overpassResponse());

    List<String> ids = data.districts().stream().map(DistrictArea::districtId).toList();
    assertEquals(List.of("testgem-westdorp", "testgem-oostdorp"), ids);
    assertEquals(4, data.districts().getFirst().boundary().size());
  }

  @Test
  void testParseKeepsOnlyNamedWays() {
    MunicipalityData data = parser.parse(TestFixtures.TESTGEM, TestFixtures.overpassResponse());

    List<Long> ids = data.ways().stream().map(RawWay::osmId).toList();
    assertEquals(List.of(1L, 2L, 3L, 4L, 5L, 7L), ids);
    assertEquals(5.03, data.ways().get(1).points().getFirst().lon());
    assertEquals(51.15, data.ways().get(1).points().getFirst().lat());
  }

  @Test
  void testParseComputesBoundsOfMunicipality() {
    MunicipalityData data = parser.parse(TestFixtures.TESTGEM, TestFixtures.overpassResponse());

    assertEquals(5.00, data.bounds().minLon());
    assertEquals(51.20, data.bounds().maxLat());
  }

  @Test
  void testParseWithoutDistrictsUsesMunicipalityAsOnlyDistrict() {
    List<OverpassElement> withoutDistricts =
        TestFixtures.overpassResponse().elements().stream()
            .filter(element -> !"9".equals(element.tag("admin_level")))
            .toList();

    MunicipalityData data =
        parser.parse(TestFixtures.TESTGEM, new OverpassResponse(withoutDistricts, null));

    assertEquals(1, data.districts().size());
    assertEquals("testgem-testgem", data.districts().getFirst().districtId());
    assertEquals("Testgem", data.districts().getFirst().name());
  }

  @Test
  void testParseWithoutMunicipalityBoundaryFails() {
    List<OverpassElement> onlyWays =
        TestFixtures.overpassResponse().elements().stream()
            .filter(element -> "way".equals(element.type()))
            .toList();

    assertThrows(
        OverpassUnavailableException.class,
        () -> parser.parse(TestFixtures.TESTGEM, new OverpassResponse(onlyWays, null)));
  }
}
