package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import be.stepire.mapservice.dto.GeoBounds;
import be.stepire.mapservice.exception.BboxTooLargeException;
import be.stepire.mapservice.exception.InvalidBboxException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Unit tests van het lezen en controleren van de parameter bbox. */
class BboxParserUnitTest {

  private final BboxParser parser = new BboxParser();

  @Test
  void testParseValidBbox() {
    GeoBounds bounds = parser.parse("5.10, 51.15,5.12,51.16");

    assertEquals(new GeoBounds(5.10, 51.15, 5.12, 51.16), bounds);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        " ",
        "5.1,51.1,5.2",
        "5.1,51.1,5.2,51.2,9",
        "a,51.1,5.2,51.2",
        "NaN,51.1,5.2,51.2",
        "5.2,51.1,5.1,51.2",
        "5.1,51.2,5.2,51.1",
        "5.1,51.1,5.1,51.2",
        "181,51.1,182,51.2",
        "5.1,91,5.2,92"
      })
  void testParseRejectsInvalidBbox(String bbox) {
    assertThrows(InvalidBboxException.class, () -> parser.parse(bbox));
  }

  @Test
  void testParseRejectsTooWideArea() {
    assertThrows(BboxTooLargeException.class, () -> parser.parse("5.0,51.10,5.5,51.12"));
  }

  @Test
  void testParseRejectsTooHighArea() {
    assertThrows(BboxTooLargeException.class, () -> parser.parse("5.0,51.0,5.05,51.5"));
  }

  @Test
  void testParseAcceptsAreaJustWithinLimit() {
    GeoBounds bounds = parser.parse("5.0,51.0,5.09,51.06");

    assertEquals(5.09, bounds.maxLon());
  }
}
