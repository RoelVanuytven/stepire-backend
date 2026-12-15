package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import be.stepire.mapservice.TestFixtures;
import be.stepire.mapservice.config.MapProperties;
import be.stepire.mapservice.exception.OverpassUnavailableException;
import be.stepire.mapservice.model.Municipality;
import be.stepire.mapservice.repository.MunicipalityRepository;
import be.stepire.mapservice.repository.StreetWayRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Unit tests van het inladen: de wachtrij volgen, de grensregel, doorgaan na een mislukking. */
class MapDataLoaderUnitTest {

  private static final Instant NOW = Instant.parse("2026-12-15T23:00:00Z");

  private final MunicipalityRepository municipalityRepository = mock(MunicipalityRepository.class);
  private final StreetWayRepository streetWayRepository = mock(StreetWayRepository.class);
  private final LoadQueue loadQueue = mock(LoadQueue.class);
  private final OverpassClient overpassClient = mock(OverpassClient.class);
  private final MunicipalityImporter importer = mock(MunicipalityImporter.class);
  private final GeometryCalculator geometry = new GeometryCalculator();
  private final SlugMaker slugMaker = new SlugMaker();

  @BeforeEach
  void answerWithFixture() {
    when(overpassClient.fetchMunicipality("99999")).thenReturn(TestFixtures.overpassResponse());
    when(streetWayRepository.findClaimedElsewhere(anyCollection(), eq("testgem")))
        .thenReturn(List.of());
  }

  @Test
  void testLoadStoresAssembledStreets() {
    int streets = loader(true).load(TestFixtures.TESTGEM);

    assertEquals(3, streets);
    verify(importer).store(eq(TestFixtures.TESTGEM), any(), any());
  }

  @Test
  void testWaysOfAnotherMunicipalityAreLeftOut() {
    when(streetWayRepository.findClaimedElsewhere(anyCollection(), eq("testgem")))
        .thenReturn(List.of(3L));

    assertEquals(2, loader(true).load(TestFixtures.TESTGEM));
  }

  @Test
  void testLoadNextTakesTheMunicipalityFromTheQueueAndNotesTheAttempt() {
    when(loadQueue.next()).thenReturn(Optional.of(testgemRow()));

    loader(true).loadNext();

    verify(municipalityRepository).markAttempt("testgem", NOW);
    verify(importer).store(eq(TestFixtures.TESTGEM), any(), any());
  }

  @Test
  void testEmptyQueueDoesNothing() {
    when(loadQueue.next()).thenReturn(Optional.empty());

    loader(true).loadNext();

    verifyNoInteractions(overpassClient, importer);
  }

  @Test
  void testFailureIsNotThrownSoTheQueueGoesOn() {
    when(overpassClient.fetchMunicipality("99999"))
        .thenThrow(new OverpassUnavailableException("alle servers plat"));

    boolean loaded = loader(true).tryLoad(testgemRow());

    assertFalse(loaded);
    verify(municipalityRepository).markAttempt("testgem", NOW);
    verify(importer, never()).store(any(), any(), any());
  }

  @Test
  void testSuccessfulTryReturnsTrue() {
    assertTrue(loader(true).tryLoad(testgemRow()));
  }

  @Test
  void testLoadingSwitchedOffDoesNothing() {
    loader(false).loadNext();

    verifyNoInteractions(overpassClient, importer, loadQueue, municipalityRepository);
  }

  private Municipality testgemRow() {
    return Municipality.builder()
        .id("testgem")
        .name("Testgem")
        .nisCode("99999")
        .province("Antwerpen")
        .build();
  }

  private MapDataLoader loader(boolean loadOnStartup) {
    MapProperties properties =
        new MapProperties(
            loadOnStartup, true, Duration.ofSeconds(5), List.of("https://een.example"), List.of());
    return new MapDataLoader(
        properties,
        municipalityRepository,
        streetWayRepository,
        loadQueue,
        overpassClient,
        new OverpassParser(geometry, slugMaker),
        new StreetAssembler(new DistrictLocator(geometry), geometry, slugMaker),
        importer,
        Clock.fixed(NOW, ZoneOffset.UTC));
  }
}
