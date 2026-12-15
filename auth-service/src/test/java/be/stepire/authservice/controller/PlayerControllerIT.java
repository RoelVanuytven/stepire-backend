package be.stepire.authservice.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.authservice.AbstractIT;
import be.stepire.authservice.dto.MunicipalityEmpire;
import be.stepire.authservice.dto.PlayerTotals;
import be.stepire.authservice.dto.ShieldStatus;
import be.stepire.authservice.model.Player;
import be.stepire.authservice.repository.PlayerReportRepository;
import be.stepire.authservice.repository.PlayerRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Integratietests voor {@code /api/players/me}, met een echte MySQL. De header {@code X-Player-Id}
 * bootst na wat de gateway doorgeeft nadat ze het token gecontroleerd heeft.
 */
class PlayerControllerIT extends AbstractIT {

  private static final String PLAYER_ID = "11111111-2222-3333-4444-555555555555";
  private static final String OTHER_ID = "99999999-8888-7777-6666-555555555555";

  @Autowired private PlayerRepository playerRepository;
  @Autowired private PlayerReportRepository reportRepository;

  @BeforeEach
  void setUp() {
    reportRepository.deleteAll();
    playerRepository.deleteAll();
    playerRepository.save(newPlayer(PLAYER_ID, "StapGraaf42", "stap@example.com"));
    playerRepository.save(newPlayer(OTHER_ID, "AndereSpeler", "ander@example.com"));
  }

  @Test
  void testGetMeReturnsOwnProfile() throws Exception {
    mockMvc
        .perform(get("/api/players/me").header(PlayerController.PLAYER_ID_HEADER, PLAYER_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.playerId").value(PLAYER_ID))
        .andExpect(jsonPath("$.playerName").value("StapGraaf42"))
        .andExpect(jsonPath("$.email").value("stap@example.com"))
        .andExpect(jsonPath("$.empireMeters").value(0));
  }

  @Test
  void testGetMeWithoutPlayerHeaderReturns401() throws Exception {
    mockMvc
        .perform(get("/api/players/me"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void testGetMeOfDeletedAccountReturns401() throws Exception {
    mockMvc
        .perform(get("/api/players/me").header(PlayerController.PLAYER_ID_HEADER, "bestaat-niet"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"));
  }

  @Test
  void testUpdateMeChangesNameAndColor() throws Exception {
    update("{\"playerName\":\"NieuweNaam\",\"color\":\"#8A6A88\"}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.playerName").value("NieuweNaam"))
        .andExpect(jsonPath("$.color").value("#8A6A88"));

    Player saved = playerRepository.findByPlayerId(PLAYER_ID).orElseThrow();
    assertEquals("NieuweNaam", saved.getPlayerName());
  }

  @Test
  void testUpdateMeWithInvalidColorReturns400() throws Exception {
    update("{\"color\":\"rood\"}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }

  @Test
  void testUpdateMeToExistingNameReturns409() throws Exception {
    update("{\"playerName\":\"anderespeler\"}")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("PLAYER_ALREADY_EXISTS"));
  }

  @Test
  void testDeleteMeRemovesOnlyOwnAccount() throws Exception {
    mockMvc
        .perform(delete("/api/players/me").header(PlayerController.PLAYER_ID_HEADER, PLAYER_ID))
        .andExpect(status().isNoContent());

    assertTrue(playerRepository.findByPlayerId(PLAYER_ID).isEmpty());
    assertTrue(playerRepository.findByPlayerId(OTHER_ID).isPresent());
    verify(gameDataClient).deleteAllOf(PLAYER_ID);
  }

  @Test
  void testGetMeShowsEmpireAndPointsFromScoreService() throws Exception {
    when(gameDataClient.totalsOf(PLAYER_ID))
        .thenReturn(
            new PlayerTotals(
                12400,
                3210,
                List.of(new MunicipalityEmpire("balen", 12400)),
                new ShieldStatus(false, 4, 3)));

    mockMvc
        .perform(get("/api/players/me").header(PlayerController.PLAYER_ID_HEADER, PLAYER_ID))
        .andExpect(jsonPath("$.empireMeters").value(12400))
        .andExpect(jsonPath("$.points").value(3210))
        .andExpect(jsonPath("$.empireByMunicipality[0].municipalityId").value("balen"))
        .andExpect(jsonPath("$.shield.activeStreakDays").value(4))
        .andExpect(jsonPath("$.shield.daysToShield").value(3));
  }

  @Test
  void testInternalLookupGivesNameAndColorButNoEmail() throws Exception {
    mockMvc
        .perform(
            post("/api/internal/players/lookup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerIds\":[\"" + PLAYER_ID + "\",\"onbekend\"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].playerId").value(PLAYER_ID))
        .andExpect(jsonPath("$[0].playerName").isNotEmpty())
        .andExpect(jsonPath("$[0].color").isNotEmpty())
        .andExpect(jsonPath("$[0].email").doesNotExist());
  }

  private ResultActions update(String json) throws Exception {
    return mockMvc.perform(
        put("/api/players/me")
            .header(PlayerController.PLAYER_ID_HEADER, PLAYER_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json));
  }

  private static Player newPlayer(String playerId, String playerName, String email) {
    return Player.builder()
        .playerId(playerId)
        .playerName(playerName)
        .email(email)
        .passwordHash("$2a$10$nietechtmaarlanggenoegvooreenhashvan60tekens0123456789ab")
        .color("#C4552D")
        .thirteenOrOlder(true)
        .createdAt(Instant.parse("2027-01-01T10:00:00Z"))
        .build();
  }

  @Test
  void testReportAnotherPlayerNameOnce() throws Exception {
    String body = "{\"playerName\":\"anderespeler\",\"reason\":\"scheldwoord\"}";

    mockMvc
        .perform(
            post("/api/players/report")
                .header(PlayerController.PLAYER_ID_HEADER, PLAYER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(
            post("/api/players/report")
                .header(PlayerController.PLAYER_ID_HEADER, PLAYER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isNoContent());

    assertEquals(1, reportRepository.count());
    assertEquals("AndereSpeler", reportRepository.findAll().getFirst().getPlayerName());
  }

  @Test
  void testReportUnknownOrOwnNameFails() throws Exception {
    mockMvc
        .perform(
            post("/api/players/report")
                .header(PlayerController.PLAYER_ID_HEADER, PLAYER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerName\":\"Niemand\"}"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"));
    mockMvc
        .perform(
            post("/api/players/report")
                .header(PlayerController.PLAYER_ID_HEADER, PLAYER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"playerName\":\"StapGraaf42\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("CANNOT_REPORT_SELF"));
  }
}
