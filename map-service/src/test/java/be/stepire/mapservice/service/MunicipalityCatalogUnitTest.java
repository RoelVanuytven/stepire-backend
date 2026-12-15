package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import be.stepire.mapservice.config.MapProperties;
import be.stepire.mapservice.config.MunicipalitySeed;
import be.stepire.mapservice.dto.OverpassBounds;
import be.stepire.mapservice.dto.OverpassElement;
import be.stepire.mapservice.dto.OverpassResponse;
import be.stepire.mapservice.exception.OverpassUnavailableException;
import be.stepire.mapservice.model.Municipality;
import be.stepire.mapservice.repository.MunicipalityRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Unit tests van de lijst van alle Belgische gemeenten. */
class MunicipalityCatalogUnitTest {

  private static final MunicipalitySeed BALEN =
      new MunicipalitySeed("balen", "Balen", "13003", "Antwerpen");

  private final MunicipalityRepository repository = mock(MunicipalityRepository.class);
  private final OverpassClient overpassClient = mock(OverpassClient.class);

  @Test
  void testSeedIsAddedWhenMissing() {
    when(repository.findById("balen")).thenReturn(Optional.empty());

    catalog(true, true).registerSeeds();

    ArgumentCaptor<Municipality> saved = ArgumentCaptor.forClass(Municipality.class);
    verify(repository).save(saved.capture());
    assertEquals("13003", saved.getValue().getNisCode());
    assertEquals(null, saved.getValue().getLoadedAt());
  }

  @Test
  void testExistingSeedOnlyGetsItsMissingCode() {
    Municipality old = Municipality.builder().id("balen").name("Balen").build();
    when(repository.findById("balen")).thenReturn(Optional.of(old));

    catalog(true, true).registerSeeds();

    assertEquals("13003", old.getNisCode());
    assertEquals("Antwerpen", old.getProvince());
    verify(repository).save(old);
  }

  @Test
  void testRefreshAddsNewAndUpdatesKnownMunicipalities() {
    when(overpassClient.fetchCatalog()).thenReturn(manyMunicipalities(450));
    when(repository.findByNisCode(any())).thenReturn(Optional.empty());
    when(repository.findByNisCode("10000"))
        .thenReturn(Optional.of(Municipality.builder().id("balen").build()));
    when(repository.existsById(any())).thenReturn(false);

    int count = catalog(true, true).refresh();

    assertEquals(450, count);
    verify(repository)
        .updateFromCatalog("balen", "Gemeente 0", "Antwerpen", "10000", 5.0, 51.0, 5.1, 51.1);
    verify(repository, times(449)).save(any(Municipality.class));
  }

  @Test
  void testIncompleteListIsRefused() {
    when(overpassClient.fetchCatalog()).thenReturn(manyMunicipalities(12));

    assertThrows(OverpassUnavailableException.class, () -> catalog(true, true).refresh());
    verify(repository, never()).save(any(Municipality.class));
  }

  @Test
  void testTakenIdGetsTheNisCodeBehindIt() {
    when(overpassClient.fetchCatalog()).thenReturn(manyMunicipalities(400));
    when(repository.findByNisCode(any())).thenReturn(Optional.empty());
    when(repository.existsById("gemeente-0")).thenReturn(true);

    catalog(true, true).refresh();

    ArgumentCaptor<Municipality> saved = ArgumentCaptor.forClass(Municipality.class);
    verify(repository, times(400)).save(saved.capture());
    assertEquals("gemeente-0-10000", saved.getAllValues().getFirst().getId());
    assertEquals(5.05, saved.getAllValues().getFirst().getCenterLon(), 1e-9);
  }

  @Test
  void testReadyWithoutCatalogOrAfterASuccess() {
    assertTrue(catalog(true, false).isReady());
    when(repository.countByNisCodeIsNotNull()).thenReturn(3L);
    assertFalse(catalog(true, true).isReady());
    when(repository.countByNisCodeIsNotNull()).thenReturn(565L);
    assertTrue(catalog(true, true).isReady());
  }

  @Test
  void testSwitchedOffDoesNothing() {
    catalog(false, true).refreshIfNeeded();

    verifyNoInteractions(repository, overpassClient);
  }

  private MunicipalityCatalog catalog(boolean loadOnStartup, boolean catalogEnabled) {
    MapProperties properties =
        new MapProperties(
            loadOnStartup,
            catalogEnabled,
            Duration.ofSeconds(5),
            List.of("https://een.example"),
            List.of(BALEN));
    return new MunicipalityCatalog(
        properties,
        repository,
        overpassClient,
        new CatalogParser(),
        new SlugMaker(),
        Clock.fixed(Instant.parse("2026-12-15T23:00:00Z"), ZoneOffset.UTC));
  }

  private OverpassResponse manyMunicipalities(int count) {
    List<OverpassElement> elements = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      elements.add(
          new OverpassElement(
              "relation",
              i,
              Map.of("name", "Gemeente " + i, "ref:INS", String.valueOf(10000 + i)),
              null,
              null,
              new OverpassBounds(51.0, 5.0, 51.1, 5.1)));
    }
    return new OverpassResponse(elements, null);
  }
}
