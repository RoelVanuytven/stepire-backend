package be.stepire.scoreservice.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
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
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

/**
 * Integratietest van de rankings: echte wandelingen via de score-service, rankings uit Redis.
 *
 * <p>Opzet: Aster wandelt maandag de Kerkstraat (50 punten, eigenaar). Bram wandelt maandag de
 * Molenweg (50 punten, eigenaar) en dinsdag de Kerkstraat (50 punten, gelijke stand: Aster blijft
 * eigenaar want zij was eerst).
 *
 * <ul>
 *   <li>Deelgemeente dorp-centrum: Aster 202 m / 50 p, Bram 0 m / 50 p.
 *   <li>Gemeente dorp: beiden 202 m; Bram heeft meer punten (100) en is dus Burgemeester.
 * </ul>
 */
class RankingControllerIT extends AbstractIT {

  private static final String ASTER = "aaaaaaaa-0000-0000-0000-000000000001";
  private static final String BRAM = "bbbbbbbb-0000-0000-0000-000000000002";
  private static final Instant TUESDAY = TestStreets.MONDAY.plusSeconds(24 * 3600);

  @Autowired private JsonMapper jsonMapper;

  @BeforeEach
  void knownPlayersAndWalks() throws Exception {
    when(playerClient.lookup(any()))
        .thenReturn(
            Map.of(
                ASTER, new PlayerSummary(ASTER, "Aster", "#C4552D"),
                BRAM, new PlayerSummary(BRAM, "Bram", "#8A6A88")));
    score(ASTER, TestStreets.kerkstraat(TestStreets.MONDAY));
    score(
        BRAM,
        TestStreets.walk(51.1709, TestStreets.WEST, 51.1709, TestStreets.EAST, TestStreets.MONDAY));
    score(BRAM, TestStreets.kerkstraat(TUESDAY));
  }

  private void score(String player, List<GpsPoint> points) throws Exception {
    ScoreWalkRequest request =
        new ScoreWalkRequest(
            UUID.randomUUID().toString(),
            player,
            points.getFirst().time(),
            points.getLast().time(),
            points,
            null);
    mockMvc
        .perform(
            post("/api/internal/scores/walks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)))
        .andExpect(status().isOk());
  }

  private ResultActions ranking(String path, String player) throws Exception {
    return mockMvc.perform(get("/api/rankings/" + path).header("X-Player-Id", player));
  }

  @Test
  void testMunicipalityOnEmpireGivesBurgemeesterToMostPointsOnEqualEmpire() throws Exception {
    ranking("municipality/dorp", ASTER)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].rank").value(1))
        .andExpect(jsonPath("$[0].playerName").value("Bram"))
        .andExpect(jsonPath("$[0].color").value("#8A6A88"))
        .andExpect(jsonPath("$[0].empireMeters").value(202))
        .andExpect(jsonPath("$[0].points").value(100))
        .andExpect(jsonPath("$[0].title").value("Burgemeester"))
        .andExpect(jsonPath("$[0].isMe").value(false))
        .andExpect(jsonPath("$[1].playerName").value("Aster"))
        .andExpect(jsonPath("$[1].title").value(nullValue()))
        .andExpect(jsonPath("$[1].isMe").value(true));
  }

  @Test
  void testDistrictOnPointsKeepsTheBaronFirstOnEqualPoints() throws Exception {
    ranking("district/dorp-centrum?type=points", BRAM)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].playerName").value("Aster"))
        .andExpect(jsonPath("$[0].empireMeters").value(202))
        .andExpect(jsonPath("$[0].title").value("Baron"))
        .andExpect(jsonPath("$[1].playerName").value("Bram"))
        .andExpect(jsonPath("$[1].empireMeters").value(0))
        .andExpect(jsonPath("$[1].points").value(50))
        .andExpect(jsonPath("$[1].isMe").value(true));
  }

  @Test
  void testStreetGivesTheOwnerTheTitleEigenaar() throws Exception {
    ranking("street/dorp-kerkstraat", ASTER)
        .andExpect(jsonPath("$[0].playerName").value("Aster"))
        .andExpect(jsonPath("$[0].title").value("Eigenaar"))
        .andExpect(jsonPath("$[1].playerName").value("Bram"))
        .andExpect(jsonPath("$[1].title").value(nullValue()));
  }

  @Test
  void testSearchKeepsTheRankInTheFullRanking() throws Exception {
    ranking("district/dorp-centrum?q=BRA", ASTER)
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].rank").value(2))
        .andExpect(jsonPath("$[0].playerName").value("Bram"));
  }

  @Test
  void testUnknownAreaGivesEmptyList() throws Exception {
    ranking("district/nergens", ASTER)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(0)));
  }

  @Test
  void testCountryAndProvinceGiveKoningAndGouverneur() throws Exception {
    ranking("country/be", ASTER)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].playerName").value("Bram"))
        .andExpect(jsonPath("$[0].title").value("Koning"));

    // Oude rijen zonder provincie: de aanvulling zet ze in de provincie van hun gemeente.
    scoreRepository.fillProvince("dorp", "antwerpen");
    ownerRepository.fillProvince("dorp", "antwerpen");
    ranking("province/antwerpen", ASTER)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].title").value("Gouverneur"));
  }

  @Test
  void testUnknownLevelOrTypeGives400() throws Exception {
    ranking("planeet/aarde", ASTER)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_RANKING"));
    ranking("municipality/dorp?type=snelheid", ASTER)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_RANKING"));
  }

  @Test
  void testRankingsAreStoredInRedisAndRebuiltWhenLost() throws Exception {
    assertTrue(redis.hasKey("ranking:municipality:dorp:empire"));
    redis.delete(List.of("ranking:municipality:dorp:empire", "ranking:municipality:dorp:points"));

    ranking("municipality/dorp", ASTER)
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].playerName").value("Bram"));
    assertTrue(redis.hasKey("ranking:municipality:dorp:points"));
  }

  @Test
  void testDeletedAccountDisappearsFromTheRanking() throws Exception {
    mockMvc
        .perform(delete("/api/internal/players/" + BRAM + "/scores"))
        .andExpect(status().isNoContent());

    ranking("municipality/dorp", ASTER)
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].playerName").value("Aster"))
        .andExpect(jsonPath("$[0].title").value("Burgemeester"));
  }

  @Test
  void testWithoutPlayerHeaderGives401() throws Exception {
    mockMvc.perform(get("/api/rankings/municipality/dorp")).andExpect(status().isUnauthorized());
  }
}
