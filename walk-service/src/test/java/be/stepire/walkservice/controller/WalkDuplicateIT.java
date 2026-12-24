package be.stepire.walkservice.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.walkservice.AbstractIT;
import be.stepire.walkservice.TestWalks;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import tools.jackson.databind.json.JsonMapper;

/**
 * Integratietest met een echte MongoDB: dezelfde wandeling twee keer sturen geeft één wandeling
 * (sinds 0.20.0).
 */
class WalkDuplicateIT extends AbstractIT {

  @Autowired private JsonMapper jsonMapper;

  private String create(String player) throws Exception {
    String body =
        mockMvc
            .perform(
                post("/api/walks")
                    .header("X-Player-Id", player)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(jsonMapper.writeValueAsString(TestWalks.walk("Avondwandeling", 4))))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return jsonMapper.readTree(body).get("walkId").asString();
  }

  @Test
  void testSameWalkTwiceIsStoredAndScoredOnce() throws Exception {
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());

    String first = create(PLAYER_A);
    String second = create(PLAYER_A);

    assertEquals(first, second);
    verify(scoreClient, times(1)).score(any());
    mockMvc
        .perform(get("/api/walks").header("X-Player-Id", PLAYER_A))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)));
  }

  @Test
  void testSameStartOfAnotherPlayerIsAnotherWalk() throws Exception {
    when(scoreClient.score(any())).thenReturn(TestWalks.scored());

    String mine = create(PLAYER_A);
    String theirs = create(PLAYER_B);

    assertNotEquals(mine, theirs);
  }
}
