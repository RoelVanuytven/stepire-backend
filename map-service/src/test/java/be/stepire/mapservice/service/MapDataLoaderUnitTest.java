package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import be.stepire.mapservice.TestFixtures;
import be.stepire.mapservice.config.MapProperties;
import be.stepire.mapservice.config.MunicipalitySeed;
import be.stepire.mapservice.exception.OverpassUnavailableException;
import be.stepire.mapservice.repository.MunicipalityRepository;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Unit tests van het inladen: wat al ingeladen is overslaan, en doorgaan na een mislukking. */
class MapDataLoaderUnitTest {

  private static final MunicipalitySeed OTHER =
      new MunicipalitySeed("andere", "Andere", "11111", "Antwerpen");

  private final MunicipalityRepository municipalityRepository = mock(MunicipalityRepository.class);
  private final OverpassClient overpassClient = mock(OverpassClient.class);
  private final MunicipalityImporter importer = mock(MunicipalityImporter.class);
  private final GeometryCalculator geometry = new GeometryCalculator();
  private final SlugMaker slugMaker = new SlugMaker();

  @BeforeEach
  void answerWithFixture() {
    when(overpassClient.fetchMunicipality("99999")).thenReturn(TestFixtures.overpassResponse());
  }

  @Test
  void testLoadStoresAssembledStreets() {
    int streets = loader(true).load(TestFixtures.TESTGEM);

    assertEquals(4, streets);
    verify(importer).store(eq(TestFixtures.TESTGEM), any(), any());
  }

  @Test
  void testAlreadyLoadedMunicipalityIsSkipped() {
    when(municipalityRepository.existsByIdAndLoadedAtIsNotNull("testgem")).thenReturn(true);
    when(municipalityRepository.existsByIdAndLoadedAtIsNotNull("andere")).thenReturn(true);

    loader(true).loadMissingMunicipalities();

    verifyNoInteractions(overpassClient, importer);
  }

  @Test
  void testFailureOfOneMunicipalityDoesNotStopTheNext() {
    when(overpassClient.fetchMunicipality("11111"))
        .thenThrow(new OverpassUnavailableException("alle servers plat"));

    loader(true).loadMissingMunicipalities();

    verify(importer).store(eq(TestFixtures.TESTGEM), any(), any());
    verify(importer, never()).store(eq(OTHER), any(), any());
  }

  @Test
  void testLoadingSwitchedOffDoesNothing() {
    loader(false).loadMissingMunicipalities();

    verifyNoInteractions(overpassClient, importer, municipalityRepository);
  }

  /** De gemeente die mislukt staat bewust eerst in de lijst. */
  private MapDataLoader loader(boolean loadOnStartup) {
    MapProperties properties =
        new MapProperties(
            loadOnStartup,
            Duration.ofSeconds(5),
            List.of("https://een.example"),
            List.of(OTHER, TestFixtures.TESTGEM));
    return new MapDataLoader(
        properties,
        municipalityRepository,
        overpassClient,
        new OverpassParser(geometry, slugMaker),
        new StreetAssembler(new DistrictLocator(geometry), geometry, slugMaker),
        importer);
  }
}
