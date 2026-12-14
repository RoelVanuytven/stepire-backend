package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Unit tests van de sleutels voor deelgemeenten en straten. */
class SlugMakerUnitTest {

  private final SlugMaker slugMaker = new SlugMaker();

  @Test
  void testSlugLowersAndReplacesSpaces() {
    assertEquals("oude-molse-baan", slugMaker.slug("Oude Molse Baan"));
  }

  @Test
  void testSlugRemovesAccentsAndPunctuation() {
    assertEquals("cite-sint-jozef-olmen", slugMaker.slug("Cité Sint-Jozef (Olmen)"));
  }

  @Test
  void testSlugOfOnlySymbolsFallsBack() {
    assertEquals("naamloos", slugMaker.slug("---"));
  }

  @Test
  void testSlugIsCutToMaxLength() {
    assertTrue(slugMaker.slug("a".repeat(300)).length() <= 90);
  }
}
