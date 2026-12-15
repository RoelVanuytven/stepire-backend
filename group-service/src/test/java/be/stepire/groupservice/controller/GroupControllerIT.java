package be.stepire.groupservice.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.groupservice.TestcontainersConfiguration;
import be.stepire.groupservice.dto.PlayerSummary;
import be.stepire.groupservice.repository.GroupMemberRepository;
import be.stepire.groupservice.repository.GroupWalkParticipantRepository;
import be.stepire.groupservice.repository.GroupWalkPingRepository;
import be.stepire.groupservice.repository.GroupWalkRepository;
import be.stepire.groupservice.repository.WalkGroupRepository;
import be.stepire.groupservice.service.PlayerClient;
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
import tools.jackson.databind.json.JsonMapper;

/** Integratietest van de groepen, met een echte MySQL. De auth-service (namen) is nagemaakt. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class GroupControllerIT {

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

  private ResultActions create(String player, String name) throws Exception {
    return mockMvc.perform(
        post("/api/groups")
            .header("X-Player-Id", player)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"" + name + "\",\"description\":\"Elke zondag\"}"));
  }

  private String createAndGetId(String player, String name) throws Exception {
    String body = create(player, name).andReturn().getResponse().getContentAsString();
    return jsonMapper.readTree(body).get("groupId").asString();
  }

  @Test
  void testCreateMakesOwnerAndMember() throws Exception {
    create(ASTER, "Chiro zondag")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.groupId").isNotEmpty())
        .andExpect(jsonPath("$.name").value("Chiro zondag"))
        .andExpect(jsonPath("$.ownerName").value("Aster"))
        .andExpect(jsonPath("$.memberCount").value(1))
        .andExpect(jsonPath("$.isMember").value(true))
        .andExpect(jsonPath("$.isOwner").value(true))
        .andExpect(jsonPath("$.members[0].playerName").value("Aster"))
        .andExpect(jsonPath("$.members[0].isOwner").value(true));
  }

  @Test
  void testListSearchAndMine() throws Exception {
    createAndGetId(ASTER, "Chiro zondag");
    String okra = createAndGetId(BRAM, "OKRA Balen");

    mockMvc
        .perform(get("/api/groups").header("X-Player-Id", ASTER))
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].name").value("Chiro zondag"))
        .andExpect(jsonPath("$[0].members").doesNotExist())
        .andExpect(jsonPath("$[1].isMember").value(false));
    mockMvc
        .perform(get("/api/groups").param("q", "okra").header("X-Player-Id", ASTER))
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].groupId").value(okra));
    mockMvc
        .perform(get("/api/groups").param("mine", "true").header("X-Player-Id", ASTER))
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].name").value("Chiro zondag"));
  }

  @Test
  void testJoinLeaveAndDetail() throws Exception {
    String id = createAndGetId(ASTER, "Chiro zondag");

    mockMvc
        .perform(post("/api/groups/" + id + "/join").header("X-Player-Id", BRAM))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.memberCount").value(2))
        .andExpect(jsonPath("$.isMember").value(true));
    mockMvc
        .perform(post("/api/groups/" + id + "/join").header("X-Player-Id", BRAM))
        .andExpect(jsonPath("$.memberCount").value(2));
    mockMvc
        .perform(delete("/api/groups/" + id + "/members/me").header("X-Player-Id", BRAM))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(get("/api/groups/" + id).header("X-Player-Id", BRAM))
        .andExpect(jsonPath("$.memberCount").value(1))
        .andExpect(jsonPath("$.isMember").value(false))
        .andExpect(jsonPath("$.members", hasSize(1)));
  }

  @Test
  void testUpdateAndDeleteOnlyByOwner() throws Exception {
    String id = createAndGetId(ASTER, "Chiro zondag");
    String update = "{\"name\":\"Chiro zaterdag\"}";

    mockMvc
        .perform(
            put("/api/groups/" + id)
                .header("X-Player-Id", BRAM)
                .contentType(MediaType.APPLICATION_JSON)
                .content(update))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("NOT_GROUP_OWNER"));
    mockMvc
        .perform(
            put("/api/groups/" + id)
                .header("X-Player-Id", ASTER)
                .contentType(MediaType.APPLICATION_JSON)
                .content(update))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Chiro zaterdag"))
        .andExpect(jsonPath("$.description").doesNotExist());
    mockMvc
        .perform(delete("/api/groups/" + id).header("X-Player-Id", BRAM))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(delete("/api/groups/" + id).header("X-Player-Id", ASTER))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(get("/api/groups/" + id).header("X-Player-Id", ASTER))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("GROUP_NOT_FOUND"));
  }

  @Test
  void testErrors() throws Exception {
    String id = createAndGetId(ASTER, "Chiro zondag");

    create(BRAM, "chiro ZONDAG")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("GROUP_NAME_TAKEN"));
    create(BRAM, "ab")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    create(BRAM, "De klootzakken")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("NAME_NOT_ALLOWED"));
    mockMvc
        .perform(delete("/api/groups/" + id + "/members/me").header("X-Player-Id", ASTER))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("OWNER_CANNOT_LEAVE"));
    mockMvc
        .perform(post("/api/groups/bestaat-niet/join").header("X-Player-Id", BRAM))
        .andExpect(status().isNotFound());
    mockMvc.perform(get("/api/groups")).andExpect(status().isUnauthorized());
  }

  @Test
  void testDeletedAccountLosesGroupsAndMemberships() throws Exception {
    String chiro = createAndGetId(ASTER, "Chiro zondag");
    String okra = createAndGetId(BRAM, "OKRA Balen");
    mockMvc.perform(post("/api/groups/" + okra + "/join").header("X-Player-Id", ASTER));

    mockMvc
        .perform(delete("/api/internal/players/" + ASTER + "/groups"))
        .andExpect(status().isNoContent());

    mockMvc
        .perform(get("/api/groups/" + chiro).header("X-Player-Id", BRAM))
        .andExpect(status().isNotFound());
    mockMvc
        .perform(get("/api/groups/" + okra).header("X-Player-Id", BRAM))
        .andExpect(jsonPath("$.memberCount").value(1));
  }
}
