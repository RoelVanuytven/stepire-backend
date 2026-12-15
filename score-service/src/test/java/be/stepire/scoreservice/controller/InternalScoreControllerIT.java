package be.stepire.scoreservice.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.scoreservice.AbstractIT;
import be.stepire.scoreservice.TestStreets;
import be.stepire.scoreservice.dto.GpsPoint;
import be.stepire.scoreservice.dto.PlayerSummary;
import be.stepire.scoreservice.dto.ScoreWalkRequest;
import be.stepire.scoreservice.exception.MapUnavailableException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

/** Integratietest van de punten, de eigenaars en het wissen, met een echte MySQL. */
class InternalScoreControllerIT extends AbstractIT {

  private static final String A = "aaaaaaaa-0000-0000-0000-000000000001";
  private static final String B = "bbbbbbbb-0000-0000-0000-000000000002";
  private static final Instant TUESDAY = TestStreets.MONDAY.plusSeconds(24 * 3600);

  @Autowired private JsonMapper jsonMapper;

  private ResultActions score(String walkId, String player, List<GpsPoint> points)
      throws Exception {
    return score(walkId, player, points, null);
  }

  private ResultActions score(
      String walkId, String player, List<GpsPoint> points, String weatherBonus) throws Exception {
    ScoreWalkRequest request =
        new ScoreWalkRequest(
            walkId,
            player,
            points.getFirst().time(),
            points.getLast().time(),
            points,
            weatherBonus);
    return mockMvc.perform(
        post("/api/internal/scores/walks")
            .contentType(MediaType.APPLICATION_JSON)
            .content(jsonMapper.writeValueAsString(request)));
  }

  private ResultActions score(String player, List<GpsPoint> points) throws Exception {
    return score(UUID.randomUUID().toString(), player, points);
  }

  @Test
  void testFirstWalkThroughWholeStreetGivesAllBonusesAndConquers() throws Exception {
    // 202 m = 20 punten; volledig = x 1,25; eerste keer = x 2: 50 punten.
    score(A, TestStreets.kerkstraat(TestStreets.MONDAY))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.distanceMeters").value(202))
        .andExpect(jsonPath("$.points").value(50))
        .andExpect(jsonPath("$.streets", hasSize(1)))
        .andExpect(jsonPath("$.streets[0].streetId").value("dorp-kerkstraat"))
        .andExpect(jsonPath("$.streets[0].name").value("Kerkstraat"))
        .andExpect(jsonPath("$.streets[0].conquered").value(true))
        .andExpect(jsonPath("$.streets[0].coveragePercent").value(100))
        .andExpect(jsonPath("$.breakdown.basePoints").value(20))
        .andExpect(jsonPath("$.breakdown.fullStreetPoints").value(5))
        .andExpect(jsonPath("$.breakdown.discoveryPoints").value(25))
        .andExpect(jsonPath("$.breakdown.weatherPoints").value(0));
    assertEquals(A, ownerRepository.findById("dorp-kerkstraat").orElseThrow().getPlayerId());
  }

  @Test
  void testRainBonusMultipliesThePoints() throws Exception {
    // 50 punten x 1,5 (regen) = 75.
    score("regen-1", A, TestStreets.kerkstraat(TestStreets.MONDAY), "RAIN")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.points").value(75));
  }

  @Test
  void testSameWalkTwiceCountsOnce() throws Exception {
    score("wandeling-1", A, TestStreets.kerkstraat(TestStreets.MONDAY))
        .andExpect(jsonPath("$.points").value(50));
    score("wandeling-1", A, TestStreets.kerkstraat(TestStreets.MONDAY))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.points").value(50));

    assertEquals(
        50,
        scoreRepository.findByPlayerIdAndStreetId(A, "dorp-kerkstraat").orElseThrow().getPoints());
  }

  @Test
  void testAtMostTwoPassesPerDayThenAgainTheNextDay() throws Exception {
    // Drie keer door de straat: enkel 2 x 202 m telt. 40 x 1,25 x 2 = 100.
    score(A, TestStreets.kerkstraatThreeTimes(TestStreets.MONDAY))
        .andExpect(jsonPath("$.points").value(100));
    // Dezelfde dag nog eens: niets meer.
    score(A, TestStreets.kerkstraat(TestStreets.MONDAY.plusSeconds(3600)))
        .andExpect(jsonPath("$.points").value(0))
        .andExpect(jsonPath("$.streets", hasSize(0)));
    // De dag erna: 20 x 1,25 = 25 (niet meer de eerste keer).
    score(A, TestStreets.kerkstraat(TUESDAY)).andExpect(jsonPath("$.points").value(25));

    assertEquals(
        125,
        scoreRepository.findByPlayerIdAndStreetId(A, "dorp-kerkstraat").orElseThrow().getPoints());
  }

  @Test
  void testTieKeepsFirstOwnerAndMorePointsTakesOver() throws Exception {
    score(A, TestStreets.kerkstraat(TestStreets.MONDAY));
    // B haalt evenveel punten (50), maar later: A blijft eigenaar.
    score(B, TestStreets.kerkstraat(TestStreets.MONDAY.plusSeconds(3600)))
        .andExpect(jsonPath("$.points").value(50))
        .andExpect(jsonPath("$.streets[0].conquered").value(false));
    assertEquals(A, ownerRepository.findById("dorp-kerkstraat").orElseThrow().getPlayerId());
    // De dag erna: B 75 tegen A 50. B neemt de straat over.
    score(B, TestStreets.kerkstraat(TUESDAY))
        .andExpect(jsonPath("$.streets[0].conquered").value(true));
    assertEquals(B, ownerRepository.findById("dorp-kerkstraat").orElseThrow().getPlayerId());
  }

  @Test
  void testCyclingGivesNoPointsButIsStillAnswered() throws Exception {
    List<GpsPoint> fast =
        List.of(
            new GpsPoint(TestStreets.KERK_LAT, TestStreets.WEST, TestStreets.MONDAY, 5),
            new GpsPoint(
                TestStreets.KERK_LAT, TestStreets.EAST, TestStreets.MONDAY.plusSeconds(25), 5));

    score(A, fast)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.distanceMeters").value(0))
        .andExpect(jsonPath("$.points").value(0));
    assertTrue(ownerRepository.findAll().isEmpty());
  }

  @Test
  void testMapServiceDownGives503AndNothingIsStored() throws Exception {
    when(mapClient.streetsAround(any())).thenThrow(new MapUnavailableException());

    score("wandeling-2", A, TestStreets.kerkstraat(TestStreets.MONDAY))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.code").value("MAP_UNAVAILABLE"));
    assertTrue(scoredWalkRepository.findById("wandeling-2").isEmpty());
  }

  @Test
  void testOwnersWithNameAndColorAndTotals() throws Exception {
    when(playerClient.lookup(any()))
        .thenReturn(Map.of(A, new PlayerSummary(A, "StapGraaf42", "#C4552D")));
    score(A, TestStreets.kerkstraat(TestStreets.MONDAY));

    mockMvc
        .perform(
            post("/api/internal/owners")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"streetIds\":[\"dorp-kerkstraat\",\"dorp-molenweg\"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].streetId").value("dorp-kerkstraat"))
        .andExpect(jsonPath("$[0].playerName").value("StapGraaf42"))
        .andExpect(jsonPath("$[0].color").value("#C4552D"))
        .andExpect(jsonPath("$[0].points").value(50));
    mockMvc
        .perform(get("/api/internal/players/" + A + "/totals"))
        .andExpect(jsonPath("$.empireMeters").value(202))
        .andExpect(jsonPath("$.points").value(50))
        .andExpect(jsonPath("$.municipalities", hasSize(1)))
        .andExpect(jsonPath("$.municipalities[0].empireMeters").value(202))
        .andExpect(jsonPath("$.shield.active").value(false))
        .andExpect(jsonPath("$.shield.activeStreakDays").value(0))
        .andExpect(jsonPath("$.shield.daysToShield").value(7));
    mockMvc
        .perform(get("/api/internal/players/" + B + "/totals"))
        .andExpect(jsonPath("$.empireMeters").value(0))
        .andExpect(jsonPath("$.points").value(0));
  }

  @Test
  void testDeletingAPlayerGivesHisStreetsToTheNextBest() throws Exception {
    score(A, TestStreets.kerkstraat(TestStreets.MONDAY));
    score(B, TestStreets.kerkstraat(TestStreets.MONDAY.plusSeconds(3600)));
    score(B, TestStreets.kerkstraat(TUESDAY));

    mockMvc
        .perform(delete("/api/internal/players/" + B + "/scores"))
        .andExpect(status().isNoContent());

    assertEquals(A, ownerRepository.findById("dorp-kerkstraat").orElseThrow().getPlayerId());
    assertTrue(scoreRepository.findByPlayerId(B).isEmpty());
    mockMvc
        .perform(delete("/api/internal/players/" + A + "/scores"))
        .andExpect(status().isNoContent());
    assertTrue(ownerRepository.findAll().isEmpty());
  }

  @Test
  void testInvalidRequestGivesFixedErrorForm() throws Exception {
    mockMvc
        .perform(
            post("/api/internal/scores/walks")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"walkId\":\"\",\"points\":[]}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }
}
