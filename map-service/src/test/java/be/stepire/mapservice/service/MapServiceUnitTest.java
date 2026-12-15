package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import be.stepire.mapservice.dto.GeoBounds;
import be.stepire.mapservice.dto.MunicipalityResponse;
import be.stepire.mapservice.dto.OwnerInfo;
import be.stepire.mapservice.dto.StreetResponse;
import be.stepire.mapservice.exception.InvalidBboxException;
import be.stepire.mapservice.mapper.MunicipalityMapper;
import be.stepire.mapservice.mapper.StreetMapper;
import be.stepire.mapservice.model.District;
import be.stepire.mapservice.model.Municipality;
import be.stepire.mapservice.model.Street;
import be.stepire.mapservice.repository.DistrictRepository;
import be.stepire.mapservice.repository.MunicipalityRepository;
import be.stepire.mapservice.repository.StoryDateRepository;
import be.stepire.mapservice.repository.StreetRepository;
import be.stepire.mapservice.repository.StreetStoryRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests van de servicelaag van de kaart, met nagemaakte repositories. */
@ExtendWith(MockitoExtension.class)
class MapServiceUnitTest {

  @Mock private MunicipalityRepository municipalityRepository;
  @Mock private DistrictRepository districtRepository;
  @Mock private StreetRepository streetRepository;
  @Mock private OwnerClient ownerClient;
  @Mock private StreetStoryRepository storyRepository;
  @Mock private StoryDateRepository dateRepository;
  @Mock private MapCoverage mapCoverage;

  private MapService mapService;

  @BeforeEach
  void setUp() {
    mapService =
        new MapService(
            municipalityRepository,
            districtRepository,
            streetRepository,
            new BboxParser(),
            new MunicipalityMapper(),
            new StreetMapper(),
            ownerClient,
            new GoldenStreetChecker(Clock.systemUTC(), 0),
            new StreetAnniversaries(
                storyRepository, dateRepository, new StoryCalendar(), Clock.systemUTC()),
            mapCoverage);
  }

  @Test
  void testGetMunicipalitiesGroupsDistrictsPerMunicipality() {
    // Arrange
    when(municipalityRepository.findAllByOrderByNameAsc())
        .thenReturn(List.of(municipality("balen", "Balen"), municipality("mol", "Mol")));
    when(districtRepository.findAllByOrderByNameAsc())
        .thenReturn(
            List.of(
                district("balen-balen", "balen", "Balen"),
                district("mol-mol", "mol", "Mol"),
                district("balen-olmen", "balen", "Olmen")));

    // Act
    List<MunicipalityResponse> result = mapService.getMunicipalities();

    // Assert
    assertEquals(2, result.size());
    assertEquals("balen", result.getFirst().municipalityId());
    assertEquals(List.of(5.1, 51.2), result.getFirst().center());
    assertEquals(2, result.getFirst().districts().size());
    assertEquals("balen-olmen", result.getFirst().districts().get(1).districtId());
    assertEquals(1, result.get(1).districts().size());
  }

  @Test
  void testGetMunicipalitiesWithoutDistrictsGivesEmptyList() {
    when(municipalityRepository.findAllByOrderByNameAsc())
        .thenReturn(List.of(municipality("geel", "Geel")));
    when(districtRepository.findAllByOrderByNameAsc()).thenReturn(List.of());

    assertEquals(List.of(), mapService.getMunicipalities().getFirst().districts());
  }

  @Test
  void testGetMunicipalitiesShowsWaitingMunicipalityWithBoundsAsNotLoaded() {
    Municipality waiting = municipality("dessel", "Dessel");
    waiting.setLoadedAt(null);
    waiting.setMinLon(5.0);
    waiting.setMinLat(51.2);
    waiting.setMaxLon(5.2);
    waiting.setMaxLat(51.3);
    Municipality unknown = municipality("leeg", "Leeg");
    unknown.setLoadedAt(null);
    when(municipalityRepository.findAllByOrderByNameAsc())
        .thenReturn(List.of(municipality("balen", "Balen"), waiting, unknown));
    when(districtRepository.findAllByOrderByNameAsc()).thenReturn(List.of());

    List<MunicipalityResponse> result = mapService.getMunicipalities();

    assertEquals(2, result.size());
    assertTrue(result.getFirst().loaded());
    assertFalse(result.get(1).loaded());
    assertEquals(List.of(5.0, 51.2, 5.2, 51.3), result.get(1).bounds());
    assertEquals(0, result.get(1).totalLengthMeters());
  }

  @Test
  void testGetMunicipalitiesUsesStoredLengthWithoutSumming() {
    Municipality balen = municipality("balen", "Balen");
    balen.setTotalLengthMeters(123_456L);
    when(municipalityRepository.findAllByOrderByNameAsc()).thenReturn(List.of(balen));
    when(districtRepository.findAllByOrderByNameAsc()).thenReturn(List.of());

    assertEquals(123_456L, mapService.getMunicipalities().getFirst().totalLengthMeters());
    verify(streetRepository, never()).sumLengthPerMunicipality();
  }

  @Test
  void testIsCompleteAsksCoverageForTheParsedArea() {
    when(mapCoverage.isComplete(new GeoBounds(5.0, 51.1, 5.05, 51.15))).thenReturn(false);

    assertFalse(mapService.isComplete("5.0,51.1,5.05,51.15"));
  }

  @Test
  void testGetStreetsPassesBoundsAndMapsResult() {
    // Arrange
    Street street =
        Street.builder()
            .streetId("balen-olmen-kerkstraat")
            .districtId("balen-olmen")
            .district(district("balen-olmen", "balen", "Olmen"))
            .name("Kerkstraat")
            .lengthMeters(340)
            .geometry("[[[5.10000,51.15000],[5.11000,51.15000]]]")
            .build();
    when(streetRepository.findInBounds(5.10, 51.15, 5.12, 51.16)).thenReturn(List.of(street));

    // Act
    List<StreetResponse> result = mapService.getStreets("5.10,51.15,5.12,51.16");

    // Assert
    assertEquals(1, result.size());
    StreetResponse response = result.getFirst();
    assertEquals("balen-olmen-kerkstraat", response.streetId());
    assertEquals("balen-olmen", response.districtId());
    assertEquals("balen", response.municipalityId());
    assertEquals(340, response.lengthMeters());
    assertEquals("[[[5.10000,51.15000],[5.11000,51.15000]]]", response.lines());
    assertNull(response.ownerName());
    assertNull(response.ownerColor());
  }

  @Test
  void testGetStreetsAddsOwnerNameAndColor() {
    Street street =
        Street.builder()
            .streetId("balen-olmen-kerkstraat")
            .districtId("balen-olmen")
            .name("Kerkstraat")
            .geometry("[]")
            .build();
    when(streetRepository.findInBounds(5.10, 51.15, 5.12, 51.16)).thenReturn(List.of(street));
    when(ownerClient.owners(List.of("balen-olmen-kerkstraat")))
        .thenReturn(
            Map.of(
                "balen-olmen-kerkstraat",
                new OwnerInfo("balen-olmen-kerkstraat", "StapGraaf42", "#C4552D")));

    StreetResponse response = mapService.getStreets("5.10,51.15,5.12,51.16").getFirst();

    assertEquals("StapGraaf42", response.ownerName());
    assertEquals("#C4552D", response.ownerColor());
  }

  @Test
  void testStreetsWithoutOwnersDoesNotAskTheScoreService() {
    when(streetRepository.findInBounds(5.10, 51.15, 5.12, 51.16)).thenReturn(List.of());

    mapService.getStreetsWithoutOwners("5.10,51.15,5.12,51.16");

    verifyNoInteractions(ownerClient);
  }

  @Test
  void testGetStreetsWithInvalidBboxDoesNotTouchTheDatabase() {
    assertThrows(InvalidBboxException.class, () -> mapService.getStreets("geen-bbox"));

    verifyNoInteractions(streetRepository);
  }

  private Municipality municipality(String id, String name) {
    return Municipality.builder()
        .id(id)
        .name(name)
        .centerLon(5.1)
        .centerLat(51.2)
        .loadedAt(Instant.parse("2026-12-15T00:00:00Z"))
        .build();
  }

  private District district(String id, String municipalityId, String name) {
    return District.builder().id(id).municipalityId(municipalityId).name(name).build();
  }
}
