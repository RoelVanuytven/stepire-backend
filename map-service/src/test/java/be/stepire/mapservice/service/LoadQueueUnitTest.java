package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import be.stepire.mapservice.config.MapProperties;
import be.stepire.mapservice.config.MunicipalitySeed;
import be.stepire.mapservice.model.Municipality;
import be.stepire.mapservice.repository.MunicipalityRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests van de volgorde van de wachtrij en het wachten na een mislukking. */
class LoadQueueUnitTest {

  private static final Instant NOW = Instant.parse("2026-12-15T23:00:00Z");

  private final MunicipalityRepository repository = mock(MunicipalityRepository.class);
  private final LoadQueue queue =
      new LoadQueue(
          repository,
          new MapProperties(
              true,
              true,
              Duration.ofSeconds(5),
              List.of("https://een.example"),
              List.of(new MunicipalitySeed("balen", "Balen", "13003", "Antwerpen"))),
          new GeometryCalculator(),
          Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void testRequestedMunicipalityGoesFirst() {
    Municipality far = waiting("aarlen", "85001", 5.8, 49.7);
    Municipality requested = waiting("dessel", "13006", 5.1, 51.2);
    requested.setRequestedAt(NOW.minusSeconds(30));
    candidates(far, requested, outdated("balen", "13003"));

    assertEquals("dessel", queue.next().orElseThrow().getId());
  }

  @Test
  void testOutdatedLoadedMunicipalityComesBeforeNewOnes() {
    candidates(waiting("dessel", "13006", 5.1, 51.2), outdated("mol", "13025"));

    assertEquals("mol", queue.next().orElseThrow().getId());
  }

  @Test
  void testNearestToHomeComesFirst() {
    homeIsLoadedAt(5.17, 51.17);
    candidates(waiting("aarlen", "85001", 5.8, 49.7), waiting("dessel", "13006", 5.1, 51.22));

    assertEquals("dessel", queue.next().orElseThrow().getId());
  }

  @Test
  void testMunicipalityThatJustFailedWaits() {
    Municipality failed = waiting("dessel", "13006", 5.1, 51.2);
    failed.setLoadAttempts(1);
    failed.setLastAttemptAt(NOW.minus(Duration.ofMinutes(5)));
    candidates(failed);

    assertTrue(queue.next().isEmpty());
  }

  @Test
  void testFailedMunicipalityMayTryAgainAfterItsWait() {
    Municipality failed = waiting("dessel", "13006", 5.1, 51.2);
    failed.setLoadAttempts(2);
    failed.setLastAttemptAt(NOW.minus(Duration.ofMinutes(21)));

    assertTrue(queue.mayTry(failed, NOW));
    failed.setLastAttemptAt(NOW.minus(Duration.ofMinutes(19)));
    assertFalse(queue.mayTry(failed, NOW));
  }

  @Test
  void testWaitDoublesUpToSixHours() {
    assertEquals(Duration.ofMinutes(10), LoadQueue.waitAfter(1));
    assertEquals(Duration.ofMinutes(20), LoadQueue.waitAfter(2));
    assertEquals(Duration.ofMinutes(160), LoadQueue.waitAfter(5));
    assertEquals(Duration.ofHours(6), LoadQueue.waitAfter(30));
  }

  @Test
  void testNothingToLoadGivesEmpty() {
    candidates();

    assertTrue(queue.next().isEmpty());
  }

  private void candidates(Municipality... municipalities) {
    when(repository.findLoadCandidates(MunicipalityImporter.LOADER_VERSION))
        .thenReturn(List.of(municipalities));
  }

  private void homeIsLoadedAt(double lon, double lat) {
    Municipality home = outdated("balen", "13003");
    home.setCenterLon(lon);
    home.setCenterLat(lat);
    when(repository.findAllById(any())).thenReturn(List.of(home));
  }

  private Municipality waiting(String id, String nis, double lon, double lat) {
    return Municipality.builder()
        .id(id)
        .name(id)
        .nisCode(nis)
        .centerLon(lon)
        .centerLat(lat)
        .minLon(lon - 0.05)
        .minLat(lat - 0.05)
        .maxLon(lon + 0.05)
        .maxLat(lat + 0.05)
        .build();
  }

  private Municipality outdated(String id, String nis) {
    return Municipality.builder()
        .id(id)
        .name(id)
        .nisCode(nis)
        .loadedAt(NOW.minus(Duration.ofDays(1)))
        .loaderVersion(1)
        .build();
  }
}
