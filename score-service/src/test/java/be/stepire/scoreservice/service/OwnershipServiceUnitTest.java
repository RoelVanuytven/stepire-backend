package be.stepire.scoreservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import be.stepire.scoreservice.dto.StreetArea;
import be.stepire.scoreservice.model.StreetOwner;
import be.stepire.scoreservice.model.StreetScore;
import be.stepire.scoreservice.repository.StreetOwnerRepository;
import be.stepire.scoreservice.repository.StreetScoreRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests: wie is de eigenaar? */
@ExtendWith(MockitoExtension.class)
class OwnershipServiceUnitTest {

  private static final String STREET = "dorp-kerkstraat";
  private static final StreetArea AREA = new StreetArea(STREET, "dorp-centrum", "dorp", 202);
  private static final Instant EARLY = Instant.parse("2026-12-14T09:00:00Z");
  private static final Instant LATE = Instant.parse("2026-12-14T10:00:00Z");
  private static final Instant NOW = Instant.parse("2026-12-14T11:00:00Z");

  @Mock private StreetScoreRepository scoreRepository;
  @Mock private StreetOwnerRepository ownerRepository;

  private OwnershipService service;

  @BeforeEach
  void setUp() {
    service = new OwnershipService(scoreRepository, ownerRepository);
  }

  @Test
  void testMostPointsWins() {
    when(scoreRepository.findByStreetId(STREET))
        .thenReturn(List.of(score("a", 40, EARLY), score("b", 55, LATE)));
    when(ownerRepository.findById(STREET)).thenReturn(Optional.empty());

    Optional<String> owner = service.recompute(AREA, NOW);

    assertEquals(Optional.of("b"), owner);
    ArgumentCaptor<StreetOwner> saved = ArgumentCaptor.forClass(StreetOwner.class);
    verify(ownerRepository).save(saved.capture());
    assertEquals(55, saved.getValue().getPoints());
    assertEquals(202, saved.getValue().getLengthMeters());
    assertEquals("dorp-centrum", saved.getValue().getDistrictId());
    assertEquals("dorp", saved.getValue().getMunicipalityId());
    assertEquals(NOW, saved.getValue().getSince());
  }

  @Test
  void testTieGoesToWhoReachedItFirst() {
    when(scoreRepository.findByStreetId(STREET))
        .thenReturn(List.of(score("b", 50, LATE), score("a", 50, EARLY)));
    when(ownerRepository.findById(STREET)).thenReturn(Optional.empty());

    assertEquals(Optional.of("a"), service.recompute(AREA, NOW));
  }

  @Test
  void testSameOwnerKeepsSinceAndGetsNewPoints() {
    StreetOwner current =
        StreetOwner.builder().streetId(STREET).playerId("a").points(50).since(EARLY).build();
    when(scoreRepository.findByStreetId(STREET)).thenReturn(List.of(score("a", 75, LATE)));
    when(ownerRepository.findById(STREET)).thenReturn(Optional.of(current));

    service.recompute(AREA, NOW);

    assertEquals(EARLY, current.getSince());
    assertEquals(75, current.getPoints());
    verify(ownerRepository).save(current);
  }

  @Test
  void testNoPointsLeftMakesStreetFree() {
    when(scoreRepository.findByStreetId(STREET)).thenReturn(List.of());

    assertTrue(service.recompute(AREA, NOW).isEmpty());
    verify(ownerRepository).deleteById(STREET);
  }

  private StreetScore score(String player, int points, Instant reachedAt) {
    return StreetScore.builder()
        .playerId(player)
        .streetId(STREET)
        .points(points)
        .reachedAt(reachedAt)
        .build();
  }
}
