package be.stepire.walkservice.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.walkservice.AbstractIT;
import be.stepire.walkservice.TestWalks;
import be.stepire.walkservice.dto.WalkRequest;
import be.stepire.walkservice.model.WalkStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import tools.jackson.databind.json.JsonMapper;

/** Integratietest van alle endpoints van de wandelingen, met een echte MongoDB. */
class WalkControllerIT extends AbstractIT {

  @Autowired private JsonMapper jsonMapper;

  private String create(String player, WalkRequest request) throws Exception {
    String body =
        mockMvc
            .perform(
                post("/api/walks")
                    .header("X-Player-Id", player)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(jsonMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return jsonMapper.readTree(body).get("walkId").asString();
  }

  @Test
  void testCreateReturnsScoredWalkWithTrack() throws Exception {
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());

    mockMvc
        .perform(
            post("/api/walks")
                .header("X-Player-Id", PLAYER_A)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(TestWalks.walk("Avondwandeling", 4))))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.walkId").isNotEmpty())
        .andExpect(jsonPath("$.name").value("Avondwandeling"))
        .andExpect(jsonPath("$.status").value("SCORED"))
        .andExpect(jsonPath("$.points").value(96))
        .andExpect(jsonPath("$.distanceMeters").value(480))
        .andExpect(jsonPath("$.streets[0].conquered").value(true))
        .andExpect(jsonPath("$.streets[0].coveragePercent").value(100))
        .andExpect(jsonPath("$.breakdown.basePoints").value(38))
        .andExpect(jsonPath("$.breakdown.discoveryPoints").value(49))
        // Rechte lijn van 4 punten: na het scoren ingekort tot begin en einde (0.17.0).
        .andExpect(jsonPath("$.track", hasSize(2)))
        .andExpect(jsonPath("$.track[0][0]").value(5.17))
        .andExpect(jsonPath("$.weatherBonus").value("NONE"));
  }

  @Test
  void testRainBonusIsStoredAndSentToTheScoreService() throws Exception {
    when(weatherClient.bonusFor(any(), any(), any())).thenReturn("RAIN");
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());

    mockMvc
        .perform(
            post("/api/walks")
                .header("X-Player-Id", PLAYER_A)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(TestWalks.walk("Regenwandeling", 4))))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.weatherBonus").value("RAIN"));
    verify(scoreClient).score(argThat(request -> "RAIN".equals(request.weatherBonus())));
  }

  @Test
  void testCreateWhileScoreServiceIsDownStoresPendingWalk() throws Exception {
    when(scoreClient.score(any())).thenThrow(new ResourceAccessException("plat"));

    String walkId = create(PLAYER_A, TestWalks.walk(null, 4));

    assertEquals(WalkStatus.PENDING, walkRepository.findAll().getFirst().getStatus());
    mockMvc
        .perform(get("/api/walks/" + walkId).header("X-Player-Id", PLAYER_A))
        .andExpect(jsonPath("$.status").value("PENDING"))
        .andExpect(jsonPath("$.points").value(0))
        .andExpect(jsonPath("$.name").value("Wandeling van 14 december"));
  }

  @Test
  void testListSearchesSortsAndShowsOnlyOwnWalks() throws Exception {
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());
    create(PLAYER_A, TestWalks.walk("Ochtendronde", 3));
    create(PLAYER_A, TestWalks.walk("Avondwandeling", 3, TestWalks.START.plusSeconds(3600)));
    create(PLAYER_B, TestWalks.walk("Avond van B", 3));

    mockMvc
        .perform(get("/api/walks").header("X-Player-Id", PLAYER_A))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].track").value(nullValue()));
    mockMvc
        .perform(
            get("/api/walks")
                .param("q", "AVOND")
                .param("sort", "points")
                .header("X-Player-Id", PLAYER_A))
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].name").value("Avondwandeling"));
    mockMvc
        .perform(get("/api/walks").param("q", "geen").header("X-Player-Id", PLAYER_A))
        .andExpect(jsonPath("$", hasSize(0)));
  }

  @Test
  void testUpdateAndDeleteOwnWalk() throws Exception {
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());
    String walkId = create(PLAYER_A, TestWalks.walk(null, 3));

    mockMvc
        .perform(
            put("/api/walks/" + walkId)
                .header("X-Player-Id", PLAYER_A)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Langs de Nete\",\"note\":\"Mooi weer\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Langs de Nete"))
        .andExpect(jsonPath("$.note").value("Mooi weer"));
    mockMvc
        .perform(delete("/api/walks/" + walkId).header("X-Player-Id", PLAYER_A))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(get("/api/walks/" + walkId).header("X-Player-Id", PLAYER_A))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("WALK_NOT_FOUND"));
  }

  @Test
  void testOtherPlayerCannotReadChangeOrDeleteWalk() throws Exception {
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());
    String walkId = create(PLAYER_A, TestWalks.walk(null, 3));

    mockMvc
        .perform(get("/api/walks/" + walkId).header("X-Player-Id", PLAYER_B))
        .andExpect(status().isNotFound());
    mockMvc
        .perform(
            put("/api/walks/" + walkId)
                .header("X-Player-Id", PLAYER_B)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Van mij\"}"))
        .andExpect(status().isNotFound());
    mockMvc
        .perform(delete("/api/walks/" + walkId).header("X-Player-Id", PLAYER_B))
        .andExpect(status().isNotFound());
    assertEquals(1, walkRepository.count());
  }

  @Test
  void testInvalidInputGivesFixedErrorForm() throws Exception {
    mockMvc
        .perform(
            post("/api/walks")
                .header("X-Player-Id", PLAYER_A)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(TestWalks.walk(null, 1))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    WalkRequest tooLong =
        new WalkRequest(
            null,
            TestWalks.START,
            TestWalks.START.plusSeconds(13 * 3600),
            TestWalks.walk(null, 3).points());
    mockMvc
        .perform(
            post("/api/walks")
                .header("X-Player-Id", PLAYER_A)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(tooLong)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_WALK"));
    mockMvc
        .perform(
            put("/api/walks/x")
                .header("X-Player-Id", PLAYER_A)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  void testMissingPlayerHeaderGives401() throws Exception {
    mockMvc
        .perform(get("/api/walks"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void testInternalDeleteRemovesAllWalksOfOnePlayer() throws Exception {
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());
    create(PLAYER_A, TestWalks.walk(null, 3));
    create(PLAYER_A, TestWalks.walk(null, 3, TestWalks.START.plusSeconds(3600)));
    create(PLAYER_B, TestWalks.walk(null, 3));

    mockMvc
        .perform(delete("/api/internal/players/" + PLAYER_A + "/walks"))
        .andExpect(status().isNoContent());

    assertEquals(1, walkRepository.count());
    assertEquals(PLAYER_B, walkRepository.findAll().getFirst().getPlayerId());
  }
}
