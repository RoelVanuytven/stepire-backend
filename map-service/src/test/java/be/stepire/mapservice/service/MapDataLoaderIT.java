package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import be.stepire.mapservice.AbstractIT;
import be.stepire.mapservice.TestFixtures;
import be.stepire.mapservice.config.MunicipalitySeed;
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

    assertEquals(3, streets);
    assertEquals(2, districtRepository.count());
    assertEquals(3, streetRepository.count());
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
    assertEquals(3, streetRepository.count());
  }

  @Test
  void testFailingOverpassLeavesDatabaseEmpty() {
    when(overpassClient.fetchMunicipality("99999"))
        .thenThrow(new OverpassUnavailableException("alle servers plat"));

    assertThrows(OverpassUnavailableException.class, () -> loader.load(TestFixtures.TESTGEM));

    assertEquals(0, municipalityRepository.count());
    assertFalse(municipalityRepository.existsByIdAndLoadedAtIsNotNull("testgem"));
  }

  @Test
  void testEveryWayIsRememberedForItsMunicipality() {
    when(overpassClient.fetchMunicipality("99999")).thenReturn(TestFixtures.overpassResponse());

    loader.load(TestFixtures.TESTGEM);
    loader.load(TestFixtures.TESTGEM);

    // Kerkstraat (1, 2, 3) en Molenweg (4); de Sint-Jozefslaan hoort bij de buurgemeente.
    assertEquals(4, streetWayRepository.count());
  }

  @Test
  void testWaysOfAnEarlierMunicipalityAreNotLoadedTwice() {
    when(overpassClient.fetchMunicipality("99999")).thenReturn(TestFixtures.overpassResponse());
    when(overpassClient.fetchMunicipality("99998")).thenReturn(TestFixtures.overpassResponse());
    loader.load(TestFixtures.TESTGEM);

    // Een (verzonnen) buur die precies dezelfde wegen terugkrijgt: die zijn al van Testgem.
    int twinStreets =
        loader.load(new MunicipalitySeed("tweeling", "Tweeling", "99998", "Antwerpen"));

    assertEquals(0, twinStreets);
    assertEquals(3, streetRepository.count());
  }

  @Test
  void testLoadingStoresBoundsLengthAndLoaderVersion() {
    when(overpassClient.fetchMunicipality("99999")).thenReturn(TestFixtures.overpassResponse());

    loader.load(TestFixtures.TESTGEM);

    Municipality municipality = municipalityRepository.findById("testgem").orElseThrow();
    assertEquals(MunicipalityImporter.LOADER_VERSION, municipality.getLoaderVersion());
    assertEquals("99999", municipality.getNisCode());
    assertEquals(5.0, municipality.getMinLon(), 1e-9);
    assertEquals(51.2, municipality.getMaxLat(), 1e-9);
    assertTrue(municipality.getTotalLengthMeters() > 0);
    assertEquals(0, municipality.getLoadAttempts());
  }
}
