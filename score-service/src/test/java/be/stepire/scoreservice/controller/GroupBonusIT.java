package be.stepire.scoreservice.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.scoreservice.AbstractIT;
import be.stepire.scoreservice.TestStreets;
import be.stepire.scoreservice.dto.GpsPoint;
import be.stepire.scoreservice.dto.ScoreWalkRequest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import tools.jackson.databind.json.JsonMapper;

/** Integratietest van de groepsbonus en de maandtotalen (voor de verenigingen). */
class GroupBonusIT extends AbstractIT {

  private static final String A = "aaaaaaaa-0000-0000-0000-000000000001";
  private static final String B = "bbbbbbbb-0000-0000-0000-000000000002";

  @Autowired private JsonMapper jsonMapper;

  @Test
  void testGroupBonusAndMonthTotals() throws Exception {
    List<GpsPoint> points = TestStreets.kerkstraat(TestStreets.MONDAY);
    ScoreWalkRequest request =
        new ScoreWalkRequest(
            "groep-1", A, points.getFirst().time(), points.getLast().time(), points, null, 1.2);
    // 50 punten x 1,2 = 60.
    mockMvc
        .perform(
            post("/api/internal/scores/walks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)))
        .andExpect(jsonPath("$.points").value(60))
        .andExpect(jsonPath("$.breakdown.groupPoints").value(10));

    mockMvc
        .perform(
            post("/api/internal/players/month-totals")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerIds\":[\"" + A + "\",\"" + B + "\"],\"month\":\"2026-12\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].playerId").value(A))
        .andExpect(jsonPath("$[0].monthPoints").value(60))
        .andExpect(jsonPath("$[0].empireMeters").value(202))
        .andExpect(jsonPath("$[1].monthPoints").value(0));
    mockMvc
        .perform(
            post("/api/internal/players/month-totals")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerIds\":[\"" + A + "\"],\"month\":\"2026-11\"}"))
        .andExpect(jsonPath("$[0].monthPoints").value(0));
  }
}
