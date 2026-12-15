package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.mapservice.dto.GeoBounds;
import be.stepire.mapservice.model.Municipality;
import be.stepire.mapservice.repository.MunicipalityRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests van "is de kaart hier volledig?" en het vooraan zetten in de rij. */
class MapCoverageUnitTest {

  private static final Instant NOW = Instant.parse("2026-12-15T23:00:00Z");
  private static final GeoBounds AREA = new GeoBounds(5.1, 51.2, 5.11, 51.21);

  private final MunicipalityRepository repository = mock(MunicipalityRepository.class);
  private final MunicipalityCatalog catalog = mock(MunicipalityCatalog.class);
  private final MapCoverage coverage =
      new MapCoverage(repository, catalog, Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void testAreaWithoutWaitingMunicipalityIsComplete() {
    when(catalog.isReady()).thenReturn(true);
    when(repository.findWaitingInBounds(5.1, 51.2, 5.11, 51.21)).thenReturn(List.of());

    assertTrue(coverage.isComplete(AREA));
    verify(repository, never()).markRequested(anyCollection(), any());
  }

  @Test
  void testWaitingMunicipalityMakesAreaIncompleteAndMovesItToTheFront() {
    when(catalog.isReady()).thenReturn(true);
    when(repository.findWaitingInBounds(5.1, 51.2, 5.11, 51.21))
        .thenReturn(List.of(Municipality.builder().id("dessel").build()));

    assertFalse(coverage.isComplete(AREA));
    verify(repository).markRequested(List.of("dessel"), NOW);
  }

  @Test
  void testAlreadyRequestedMunicipalityIsNotMarkedAgain() {
    when(catalog.isReady()).thenReturn(true);
    when(repository.findWaitingInBounds(5.1, 51.2, 5.11, 51.21))
        .thenReturn(List.of(Municipality.builder().id("dessel").requestedAt(NOW).build()));

    assertFalse(coverage.isComplete(AREA));
    verify(repository, never()).markRequested(anyCollection(), any());
  }

  @Test
  void testWithoutTheListOfBelgiumNothingIsCertain() {
    when(catalog.isReady()).thenReturn(false);

    assertFalse(coverage.isComplete(AREA));
    verify(repository, never())
        .findWaitingInBounds(anyDouble(), anyDouble(), anyDouble(), anyDouble());
  }
}
