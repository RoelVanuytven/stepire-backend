package be.stepire.scoreservice.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.scoreservice.AbstractIT;
import be.stepire.scoreservice.TestStreets;
import be.stepire.scoreservice.dto.GpsPoint;
import be.stepire.scoreservice.dto.PlayerSummary;
import be.stepire.scoreservice.dto.ScoreWalkRequest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

/** Integratietest van de meldingen en de schatkist, met een echte MySQL. */
class GameControllerIT extends AbstractIT {

  private static final String A = "aaaaaaaa-0000-0000-0000-000000000001";
  private static final String B = "bbbbbbbb-0000-0000-0000-000000000002";

  @Autowired private JsonMapper jsonMapper;

  @BeforeEach
  void knownPlayersAndTreasureStreets() {
    when(playerClient.lookup(any())).thenReturn(Map.of(B, new PlayerSummary(B, "Fien", "#D9A441")));
    when(mapClient.streetsIn(anyDouble(), anyDouble(), anyDouble(), anyDouble()))
        .thenReturn(List.of(TestStreets.KERKSTRAAT));
  }

  private ResultActions score(String player, List<GpsPoint> points) throws Exception {
    ScoreWalkRequest request =
        new ScoreWalkRequest(
            UUID.randomUUID().toString(),
            player,
            points.getFirst().time(),
            points.getLast().time(),
            points,
            null);
    return mockMvc.perform(
        post("/api/internal/scores/walks")
            .contentType(MediaType.APPLICATION_JSON)
            .content(jsonMapper.writeValueAsString(request)));
  }

  @Test
  void testConquestNotifiesThePreviousOwner() throws Exception {
    score(A, TestStreets.kerkstraat(TestStreets.MONDAY)).andExpect(status().isOk());
    score(B, TestStreets.kerkstraatThreeTimes(TestStreets.MONDAY))
        .andExpect(jsonPath("$.streets[0].conquered").value(true));

    mockMvc
        .perform(get("/api/notifications").header("X-Player-Id", A))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.unreadCount").value(1))
        .andExpect(jsonPath("$.items[0].type").value("STREET_LOST"))
        .andExpect(jsonPath("$.items[0].streetName").value("Kerkstraat"))
        .andExpect(jsonPath("$.items[0].otherPlayerName").value("Fien"))
        .andExpect(
            jsonPath("$.items[0].text").value("Fien heeft de Kerkstraat veroverd. Pak ze terug!"))
        .andExpect(jsonPath("$.items[0].read").value(false));
    mockMvc
        .perform(get("/api/notifications").header("X-Player-Id", B))
        .andExpect(jsonPath("$.unreadCount").value(0));

    mockMvc
        .perform(post("/api/notifications/read").header("X-Player-Id", A))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(get("/api/notifications").header("X-Player-Id", A))
        .andExpect(jsonPath("$.unreadCount").value(0))
        .andExpect(jsonPath("$.items[0].read").value(true));
  }

  @Test
  void testTreasureInANewStreetGivesFiftyPointsOnce() throws Exception {
    mockMvc
        .perform(get("/api/treasure?lat=51.1700&lon=5.1715").header("X-Player-Id", A))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.streetId").value("dorp-kerkstraat"))
        .andExpect(jsonPath("$.streetName").value("Kerkstraat"))
        .andExpect(jsonPath("$.found").value(false))
        .andExpect(jsonPath("$.points").value(50))
        .andExpect(jsonPath("$.position.length()").value(2));

    // Vandaag door de Kerkstraat: 50 punten + 50 van de kist.
    Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS).minusSeconds(600);
    score(A, TestStreets.kerkstraat(now))
        .andExpect(jsonPath("$.points").value(100))
        .andExpect(jsonPath("$.breakdown.treasurePoints").value(50));
    // Nog eens door de straat: de kist is al gevonden.
    score(A, TestStreets.kerkstraat(now.plusSeconds(300)))
        .andExpect(jsonPath("$.breakdown.treasurePoints").value(0));

    mockMvc
        .perform(get("/api/treasure?lat=51.1700&lon=5.1715").header("X-Player-Id", A))
        .andExpect(jsonPath("$.found").value(true));
    mockMvc
        .perform(get("/api/notifications").header("X-Player-Id", A))
        .andExpect(jsonPath("$.items[0].type").value("TREASURE_FOUND"))
        .andExpect(
            jsonPath("$.items[0].text").value("Schatkist gevonden in de Kerkstraat: +50 punten!"));
    assertEquals(1, treasureRepository.count());
  }

  @Test
  void testNoTreasureWhenEveryStreetNearbyIsKnown() throws Exception {
    score(A, TestStreets.kerkstraat(TestStreets.MONDAY)).andExpect(status().isOk());

    mockMvc
        .perform(get("/api/treasure?lat=51.1700&lon=5.1715").header("X-Player-Id", A))
        .andExpect(status().isNoContent());
  }

  @Test
  void testBadgesShowProgress() throws Exception {
    score(A, TestStreets.kerkstraat(TestStreets.MONDAY)).andExpect(status().isOk());

    mockMvc
        .perform(get("/api/badges").header("X-Player-Id", A))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].badgeId").value("ONTDEKKER"))
        .andExpect(jsonPath("$[0].progress").value(1))
        .andExpect(jsonPath("$[0].target").value(25))
        .andExpect(jsonPath("$[0].earned").value(false))
        .andExpect(jsonPath("$[1].badgeId").value("VEROVERAAR"))
        .andExpect(jsonPath("$[1].progress").value(1))
        .andExpect(jsonPath("$[2].progress").value(1))
        .andExpect(jsonPath("$[9].badgeId").value("GESCHIEDSCHRIJVER"))
        .andExpect(jsonPath("$[9].progress").value(0))
        .andExpect(jsonPath("$.length()").value(10));
  }

  @Test
  void testTreasureNeedsAValidLocation() throws Exception {
    mockMvc
        .perform(get("/api/treasure?lat=200&lon=5.17").header("X-Player-Id", A))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    mockMvc
        .perform(get("/api/treasure?lat=abc&lon=5.17").header("X-Player-Id", A))
        .andExpect(status().isBadRequest());
    mockMvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
  }
}
