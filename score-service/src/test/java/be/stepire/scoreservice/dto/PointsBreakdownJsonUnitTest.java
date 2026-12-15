package be.stepire.scoreservice.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * Unit test: een bewaarde puntenopbouw van vóór de gouden en jarige straten (zonder die velden)
 * blijft leesbaar. Zo'n JSON staat in {@code scored_walk} en wordt opnieuw gelezen als dezelfde
 * wandeling nog eens gescoord wordt.
 */
class PointsBreakdownJsonUnitTest {

  @Test
  void testOldJsonWithoutGoldenAndBirthdayPointsIsRead() {
    JsonMapper json = JsonMapper.builder().build();
    String old =
        "{\"basePoints\":20,\"fullStreetPoints\":5,\"discoveryPoints\":25,\"weatherPoints\":0,"
            + "\"treasurePoints\":0,\"groupPoints\":0}";

    PointsBreakdown breakdown = json.readValue(old, PointsBreakdown.class);

    assertEquals(0, breakdown.goldenPoints());
    assertEquals(0, breakdown.birthdayPoints());
    assertEquals(50, breakdown.total());
  }

  @Test
  void testJsonFromPhaseFourWithOnlyFourFieldsIsReadAndNewJsonRoundTrips() {
    JsonMapper json = JsonMapper.builder().build();
    String phaseFour =
        "{\"basePoints\":32,\"fullStreetPoints\":8,\"discoveryPoints\":40,\"weatherPoints\":0}";

    assertEquals(80, json.readValue(phaseFour, PointsBreakdown.class).total());
    PointsBreakdown full = new PointsBreakdown(1, 2, 3, 4, 5, 6, 7, 8);
    assertEquals(full, json.readValue(json.writeValueAsString(full), PointsBreakdown.class));
  }
}
