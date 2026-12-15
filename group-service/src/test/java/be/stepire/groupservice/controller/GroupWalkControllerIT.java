package be.stepire.groupservice.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.groupservice.TestcontainersConfiguration;
import be.stepire.groupservice.dto.PlayerMonthTotal;
import be.stepire.groupservice.dto.PlayerSummary;
import be.stepire.groupservice.model.GroupWalk;
import be.stepire.groupservice.model.GroupWalkPing;
import be.stepire.groupservice.repository.GroupMemberRepository;
import be.stepire.groupservice.repository.GroupWalkParticipantRepository;
import be.stepire.groupservice.repository.GroupWalkPingRepository;
import be.stepire.groupservice.repository.GroupWalkRepository;
import be.stepire.groupservice.repository.WalkGroupRepository;
import be.stepire.groupservice.service.PlayerClient;
import be.stepire.groupservice.service.ScoreClient;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Integratietest van groepswandelingen en de ranking van verenigingen, met een echte MySQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class GroupWalkControllerIT {

  private static final String ASTER = "aaaaaaaa-0000-0000-0000-000000000001";
  private static final String BRAM = "bbbbbbbb-0000-0000-0000-000000000002";

  @Autowired private MockMvc mockMvc;
  @Autowired private JsonMapper jsonMapper;
  @Autowired private WalkGroupRepository groupRepository;
  @Autowired private GroupMemberRepository memberRepository;
  @Autowired private GroupWalkRepository walkRepository;
  @Autowired private GroupWalkParticipantRepository participantRepository;
  @Autowired private GroupWalkPingRepository pingRepository;

  @MockitoBean private PlayerClient playerClient;
  @MockitoBean private ScoreClient scoreClient;

  @BeforeEach
  void emptyDatabaseAndKnownPlayers() {
    pingRepository.deleteAll();
    participantRepository.deleteAll();
    walkRepository.deleteAll();
    memberRepository.deleteAll();
    groupRepository.deleteAll();
    when(playerClient.lookup(any()))
        .thenReturn(
            Map.of(
                ASTER, new PlayerSummary(ASTER, "Aster", "#C4552D"),
                BRAM, new PlayerSummary(BRAM, "Bram", "#8A6A88")));
  }

  private String createGroup(String player, String name) throws Exception {
    String body =
        mockMvc
            .perform(
                post("/api/groups")
                    .header("X-Player-Id", player)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"" + name + "\"}"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    return jsonMapper.readTree(body).get("groupId").asString();
  }

  private JsonNode startWalk(String player, String groupId) throws Exception {
    String body =
        mockMvc
            .perform(post("/api/groups/" + groupId + "/walks").header("X-Player-Id", player))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return jsonMapper.readTree(body);
  }

  private ResultActions join(String player, String code) throws Exception {
    return mockMvc.perform(
        post("/api/group-walks/join")
            .header("X-Player-Id", player)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"code\":\"" + code + "\"}"));
  }

  @Test
  void testStartJoinWithCodeAndBecomeMember() throws Exception {
    String groupId = createGroup(ASTER, "Wandelclub De Wezelaars");
    JsonNode walk = startWalk(ASTER, groupId);
    String code = walk.get("code").asString();

    assertEquals(6, code.length());
    assertEquals("stepire://groepswandeling/" + code, walk.get("joinLink").asString());
    assertEquals(true, walk.get("isHost").asBoolean());
    // Nog eens starten geeft dezelfde groepswandeling.
    assertEquals(code, startWalk(ASTER, groupId).get("code").asString());

    join(BRAM, code.toLowerCase())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.groupName").value("Wandelclub De Wezelaars"))
        .andExpect(jsonPath("$.isHost").value(false))
        .andExpect(jsonPath("$.participants", hasSize(2)))
        .andExpect(jsonPath("$.participants[1].playerName").value("Bram"))
        .andExpect(jsonPath("$.participants[1].present").value(false));
    mockMvc
        .perform(get("/api/groups/" + groupId).header("X-Player-Id", BRAM))
        .andExpect(jsonPath("$.members", hasSize(2)));
  }

  @Test
  void testOnlyMembersStartAndUnknownCodesFail() throws Exception {
    String groupId = createGroup(ASTER, "Joggers van Balen");

    mockMvc
        .perform(post("/api/groups/" + groupId + "/walks").header("X-Player-Id", BRAM))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));
    join(BRAM, "ZZZZZZ")
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("GROUP_WALK_NOT_FOUND"));
  }

  @Test
  void testFifteenMinutesTogetherGivesTheGroupBonus() throws Exception {
    String groupId = createGroup(ASTER, "Gezinswandelingen Balen");
    JsonNode started = startWalk(ASTER, groupId);
    String id = started.get("groupWalkId").asString();
    join(BRAM, started.get("code").asString()).andExpect(status().isOk());

    mockMvc
        .perform(
            post("/api/group-walks/" + id + "/ping")
                .header("X-Player-Id", ASTER)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"lat\":51.2105,\"lon\":5.2201}"))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(
            post("/api/group-walks/" + id + "/ping")
                .header("X-Player-Id", ASTER)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"lat\":200,\"lon\":5.2201}"))
        .andExpect(status().isBadRequest());

    // 16 minuten samen, 10 m uit elkaar (rechtstreeks in de databank: de klok loopt niet).
    GroupWalk walk = walkRepository.findByGroupWalkId(id).orElseThrow();
    Instant start = Instant.now().truncatedTo(ChronoUnit.MINUTES).minusSeconds(3600);
    for (int i = 0; i < 16; i++) {
      Instant minute = start.plusSeconds(60L * i);
      double lat = 51.2105 + i * 0.0006;
      pingRepository.save(ping(walk, ASTER, minute, lat, 5.2201));
      pingRepository.save(ping(walk, BRAM, minute, lat, 5.22024));
    }

    mockMvc
        .perform(get("/api/internal/group-walks/" + id + "/presence").param("playerId", ASTER))
        .andExpect(jsonPath("$.presentCount").value(2))
        .andExpect(jsonPath("$.multiplier").value(1.2));
    mockMvc
        .perform(get("/api/group-walks/" + id).header("X-Player-Id", BRAM))
        .andExpect(jsonPath("$.participants[0].present").value(true))
        .andExpect(jsonPath("$.participants[1].present").value(true));
    mockMvc
        .perform(get("/api/internal/group-walks/onbekend/presence").param("playerId", ASTER))
        .andExpect(jsonPath("$.presentCount").value(1))
        .andExpect(jsonPath("$.multiplier").value(1.0));
  }

  @Test
  void testOnlyTheHostEndsAndThenTheCodeNoLongerWorks() throws Exception {
    String groupId = createGroup(ASTER, "Avondwandelaars");
    JsonNode started = startWalk(ASTER, groupId);
    String id = started.get("groupWalkId").asString();

    mockMvc
        .perform(post("/api/group-walks/" + id + "/end").header("X-Player-Id", BRAM))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("NOT_GROUP_WALK_HOST"));
    mockMvc
        .perform(post("/api/group-walks/" + id + "/end").header("X-Player-Id", ASTER))
        .andExpect(status().isNoContent());

    join(BRAM, started.get("code").asString()).andExpect(status().isNotFound());
  }

  @Test
  void testClubRankingByMonthAndByEmpire() throws Exception {
    String small = createGroup(ASTER, "Kleine Club");
    String big = createGroup(BRAM, "Grote Club");
    mockMvc
        .perform(post("/api/groups/" + big + "/join").header("X-Player-Id", ASTER))
        .andExpect(status().isOk());
    when(scoreClient.monthTotals(any(), any()))
        .thenReturn(
            Map.of(
                ASTER, new PlayerMonthTotal(ASTER, 600, 1000),
                BRAM, new PlayerMonthTotal(BRAM, 200, 5000)));

    // Klein: 600 gemiddeld; groot: (600 + 200) / 2 = 400.
    mockMvc
        .perform(get("/api/groups/rankings").header("X-Player-Id", BRAM))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].groupId").value(small))
        .andExpect(jsonPath("$[0].monthScore").value(600))
        .andExpect(jsonPath("$[0].isMine").value(false))
        .andExpect(jsonPath("$[1].monthScore").value(400))
        .andExpect(jsonPath("$[1].activeMembers").value(2))
        .andExpect(jsonPath("$[1].isMine").value(true));
    mockMvc
        .perform(get("/api/groups/rankings?type=empire").header("X-Player-Id", BRAM))
        .andExpect(jsonPath("$[0].groupId").value(big))
        .andExpect(jsonPath("$[0].empireMeters").value(6000));
    mockMvc
        .perform(get("/api/groups/rankings?type=fout").header("X-Player-Id", BRAM))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_RANKING"));
  }

  private static GroupWalkPing ping(
      GroupWalk walk, String player, Instant minute, double lat, double lon) {
    return GroupWalkPing.builder()
        .groupWalk(walk)
        .playerId(player)
        .minute(minute)
        .lat(lat)
        .lon(lon)
        .build();
  }
}
