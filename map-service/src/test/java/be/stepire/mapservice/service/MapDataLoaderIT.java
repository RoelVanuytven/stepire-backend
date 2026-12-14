package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import be.stepire.mapservice.AbstractIT;
import be.stepire.mapservice.TestFixtures;
import be.stepire.mapservice.exception.OverpassUnavailableException;
import be.stepire.mapservice.model.Municipality;
import be.stepire.mapservice.model.Street;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Integratietest van het inladen: van een (nagemaakt) antwoord van Overpass tot rijen in MySQL. */
class MapDataLoaderIT extends AbstractIT {

  @Autowired private MapDataLoader loader;

  @Test
  void testLoadStoresMunicipalityDistrictsAndStreets() {
    when(overpassClient.fetchMunicipality("99999")).thenReturn(TestFixtures.overpassResponse());

    int streets = loader.load(TestFixtures.TESTGEM);

    assertEquals(4, streets);
    assertEquals(2, districtRepository.count());
    assertEquals(4, streetRepository.count());
    Municipality municipality = municipalityRepository.findById("testgem").orElseThrow();
    assertNotNull(municipality.getLoadedAt());
    assertEquals(5.10, municipality.getCenterLon(), 0.0001);
    assertEquals(51.15, municipality.getCenterLat(), 0.0001);
    assertTrue(municipalityRepository.existsByIdAndLoadedAtIsNotNull("testgem"));
  }

  @Test
  void testStreetIsStoredWithGeometryBoundsAndOsmIds() {
    when(overpassClient.fetchMunicipality("99999")).thenReturn(TestFixtures.overpassResponse());
    loader.load(TestFixtures.TESTGEM);

    List<Street> found = streetRepository.findInBounds(5.01, 51.14, 5.05, 51.17);

    assertEquals(1, found.size());
    Street street = found.getFirst();
    assertEquals("testgem-westdorp-kerkstraat", street.getStreetId());
    assertEquals("testgem-westdorp", street.getDistrictId());
    assertEquals("1,2", street.getOsmIds());
    assertEquals(5.02, street.getMinLon(), 0.0001);
    assertEquals(51.16, street.getMaxLat(), 0.0001);
    assertTrue(street.getGeometry().startsWith("[[[5.02000,51.15000],"));
  }

  @Test
  void testLoadingTwiceReplacesInsteadOfDoubling() {
    when(overpassClient.fetchMunicipality("99999")).thenReturn(TestFixtures.overpassResponse());

    loader.load(TestFixtures.TESTGEM);
    loader.load(TestFixtures.TESTGEM);

    assertEquals(1, municipalityRepository.count());
    assertEquals(2, districtRepository.count());
    assertEquals(4, streetRepository.count());
  }

  @Test
  void testFailingOverpassLeavesDatabaseEmpty() {
    when(overpassClient.fetchMunicipality("99999"))
        .thenThrow(new OverpassUnavailableException("alle servers plat"));

    assertThrows(OverpassUnavailableException.class, () -> loader.load(TestFixtures.TESTGEM));

    assertEquals(0, municipalityRepository.count());
    assertFalse(municipalityRepository.existsByIdAndLoadedAtIsNotNull("testgem"));
  }
}
