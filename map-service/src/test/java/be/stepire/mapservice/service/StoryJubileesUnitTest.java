package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import be.stepire.mapservice.dto.JubileeResponse;
import be.stepire.mapservice.model.District;
import be.stepire.mapservice.model.StoryDate;
import be.stepire.mapservice.model.StoryDateKind;
import be.stepire.mapservice.model.StorySource;
import be.stepire.mapservice.model.Street;
import be.stepire.mapservice.model.StreetStory;
import be.stepire.mapservice.repository.StoryDateRepository;
import be.stepire.mapservice.repository.StreetRepository;
import be.stepire.mapservice.repository.StreetStoryRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests van de jubilea (x5) voor de melding de dag ervoor. */
@ExtendWith(MockitoExtension.class)
class StoryJubileesUnitTest {

  private static final String STREET_ID = "testgem-west-coutereelstraat";

  @Mock private StreetRepository streetRepository;
  @Mock private StreetStoryRepository storyRepository;
  @Mock private StoryDateRepository dateRepository;

  private StoryJubileeService service;

  @BeforeEach
  void setUp() {
    service = new StoryJubileeService(streetRepository, storyRepository, dateRepository);
  }

  @Test
  void testOnlyRoundYearsAreJubilees() {
    when(dateRepository.findByMonthAndDay(12, 16))
        .thenReturn(List.of(date(STREET_ID, 1826), date("testgem-west-andere", 1850)));
    Street street =
        Street.builder()
            .streetId(STREET_ID)
            .name("Coutereelstraat")
            .district(District.builder().id("testgem-west").municipalityId("testgem").build())
            .build();
    when(streetRepository.findByStreetIdIn(Set.of(STREET_ID))).thenReturn(List.of(street));
    when(storyRepository.findByStreetIdIn(Set.of(STREET_ID)))
        .thenReturn(
            List.of(
                StreetStory.builder()
                    .streetId(STREET_ID)
                    .title("Pieter Coutereel")
                    .source(StorySource.OPENSTREETMAP)
                    .build()));

    List<JubileeResponse> jubilees = service.jubilees(LocalDate.of(2026, 12, 16));

    assertEquals(1, jubilees.size());
    assertEquals(200, jubilees.getFirst().years());
    assertEquals(5, jubilees.getFirst().multiplier());
    assertEquals("testgem", jubilees.getFirst().municipalityId());
    assertEquals("Pieter Coutereel", jubilees.getFirst().title());
  }

  @Test
  void testNoRoundYearsGivesEmptyListWithoutMoreQueries() {
    when(dateRepository.findByMonthAndDay(3, 1)).thenReturn(List.of(date(STREET_ID, 1990)));

    assertTrue(service.jubilees(LocalDate.of(2026, 3, 1)).isEmpty());
  }

  private static StoryDate date(String streetId, int year) {
    return StoryDate.builder()
        .streetId(streetId)
        .kind(StoryDateKind.GEBOORTE)
        .month(12)
        .day(16)
        .year(year)
        .build();
  }
}
