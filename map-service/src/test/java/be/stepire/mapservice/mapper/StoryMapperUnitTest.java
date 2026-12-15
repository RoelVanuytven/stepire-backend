package be.stepire.mapservice.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import be.stepire.mapservice.model.StoryDate;
import be.stepire.mapservice.model.StoryDateKind;
import org.junit.jupiter.api.Test;

/** Unit tests van de teksten bij de dagen van een straatverhaal. */
class StoryMapperUnitTest {

  @Test
  void testLabelsPerKind() {
    assertEquals(
        "geboren op 19 maart 1826", StoryMapper.label(date(StoryDateKind.GEBOORTE, 3, 19, 1826)));
    assertEquals(
        "gestorven op 2 mei 1900", StoryMapper.label(date(StoryDateKind.STERFDAG, 5, 2, 1900)));
    assertEquals(
        "feestdag op 11 november", StoryMapper.label(date(StoryDateKind.FEESTDAG, 11, 11, null)));
    assertEquals(
        "gebeurd op 18 juni 1815", StoryMapper.label(date(StoryDateKind.GEBEURTENIS, 6, 18, 1815)));
  }

  @Test
  void testMapCompleteLinkUsesDotsAndFiveDecimals() {
    assertEquals(
        "https://mapcomplete.org/etymology?z=18&lat=51.17000&lon=5.17123",
        StoryMapper.mapCompleteUrl(51.17, 5.171234));
  }

  private static StoryDate date(StoryDateKind kind, int month, int day, Integer year) {
    return StoryDate.builder().kind(kind).month(month).day(day).year(year).build();
  }
}
