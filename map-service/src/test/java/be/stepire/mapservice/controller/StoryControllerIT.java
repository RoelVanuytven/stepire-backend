package be.stepire.mapservice.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.mapservice.AbstractIT;
import be.stepire.mapservice.TestFixtures;
import be.stepire.mapservice.dto.StoryDecisionNotice;
import be.stepire.mapservice.model.StoryDate;
import be.stepire.mapservice.model.StoryDateKind;
import be.stepire.mapservice.model.StorySource;
import be.stepire.mapservice.model.StreetStory;
import be.stepire.mapservice.service.MapDataLoader;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/** Integratietest van de straatverhalen: lezen, voorstellen, goedkeuren en jarig op de kaart. */
class StoryControllerIT extends AbstractIT {

  private static final String STREET = "testgem-westdorp-kerkstraat";
  private static final String STORY = "/api/map/streets/" + STREET + "/story";
  private static final String SUGGEST = "/api/map/streets/" + STREET + "/story-suggestions";

  @Autowired private MapDataLoader loader;

  private void loadTestgem() {
    when(overpassClient.fetchMunicipality("99999")).thenReturn(TestFixtures.overpassResponse());
    loader.load(TestFixtures.TESTGEM);
  }

  @Test
  void testStreetWithoutStoryGivesNoneAndUnknownStreetGives404() throws Exception {
    loadTestgem();

    mockMvc
        .perform(get(STORY).header("X-Player-Id", "speler-1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("NONE"))
        .andExpect(jsonPath("$.streetName").value("Kerkstraat"))
        .andExpect(jsonPath("$.suggestUrl").value(containsString("mapcomplete.org/etymology")));
    mockMvc
        .perform(get("/api/map/streets/bestaat-niet/story").header("X-Player-Id", "speler-1"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("STREET_NOT_FOUND"));
    mockMvc.perform(get(STORY)).andExpect(status().isUnauthorized());
  }

  @Test
  void testSuggestApproveAndReadTheUnlockedStory() throws Exception {
    loadTestgem();
    String body = "{\"namedAfter\":\"Pastoor Peeters\",\"note\":\"Eerste pastoor van Westdorp\"}";

    mockMvc
        .perform(
            post(SUGGEST)
                .header("X-Player-Id", "speler-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"namedAfter\":\"ab\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    mockMvc
        .perform(
            post(SUGGEST)
                .header("X-Player-Id", "speler-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("PENDING"));
    mockMvc
        .perform(
            post(SUGGEST)
                .header("X-Player-Id", "speler-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("SUGGESTION_EXISTS"));

    long id = suggestionRepository.findAll().getFirst().getId();
    mockMvc
        .perform(get("/api/internal/story-suggestions"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].streetName").value("Kerkstraat"));
    mockMvc
        .perform(post("/api/internal/story-suggestions/" + id + "/approve"))
        .andExpect(status().isNoContent());
    mockMvc
        .perform(post("/api/internal/story-suggestions/" + id + "/approve"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("SUGGESTION_DECIDED"));
    verify(storyNotifier)
        .decided(eq("speler-1"), eq(new StoryDecisionNotice(STREET, "Kerkstraat", true)));

    when(ownerClient.knownStreets(any(), any())).thenReturn(Set.of());
    mockMvc
        .perform(get(STORY).header("X-Player-Id", "speler-2"))
        .andExpect(jsonPath("$.status").value("LOCKED"))
        .andExpect(jsonPath("$.title").value("Pastoor Peeters"))
        .andExpect(jsonPath("$.text").doesNotExist());
    when(ownerClient.knownStreets(any(), any())).thenReturn(Set.of(STREET));
    mockMvc
        .perform(get(STORY).header("X-Player-Id", "speler-2"))
        .andExpect(jsonPath("$.status").value("UNLOCKED"))
        .andExpect(jsonPath("$.source").value("VOORSTEL"))
        .andExpect(jsonPath("$.text").value("Eerste pastoor van Westdorp"));
  }

  @Test
  void testDeletedAccountLosesItsSuggestions() throws Exception {
    loadTestgem();
    String body = "{\"namedAfter\":\"Pastoor Peeters\"}";
    mockMvc
        .perform(
            post(SUGGEST)
                .header("X-Player-Id", "speler-3")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isCreated());
    mockMvc
        .perform(delete("/api/internal/players/speler-3/story-suggestions"))
        .andExpect(status().isNoContent());
    mockMvc.perform(get("/api/internal/story-suggestions")).andExpect(jsonPath("$", hasSize(0)));
  }

  @Test
  void testStreetThatIsJarigTodayShowsItOnTheMap() throws Exception {
    loadTestgem();
    LocalDate today = LocalDate.now(ZoneId.of("Europe/Brussels"));
    storyRepository.save(
        StreetStory.builder()
            .streetId(STREET)
            .title("Sint-Jan")
            .source(StorySource.OPENSTREETMAP)
            .fetchedAt(Instant.now())
            .build());
    storyDateRepository.save(
        StoryDate.builder()
            .streetId(STREET)
            .kind(StoryDateKind.GEBOORTE)
            .month(today.getMonthValue())
            .day(today.getDayOfMonth())
            .year(today.getYear() - 200)
            .build());

    mockMvc
        .perform(get("/api/map/streets").param("bbox", "5.01,51.14,5.05,51.17"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].birthday.title").value("Sint-Jan"))
        .andExpect(jsonPath("$[0].birthday.years").value(200))
        .andExpect(jsonPath("$[0].birthday.multiplier").value(5))
        .andExpect(jsonPath("$[0].anniversaries", hasSize(1)));
    mockMvc
        .perform(get("/api/internal/stories/jubilees").param("date", today.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].streetId").value(STREET))
        .andExpect(jsonPath("$[0].municipalityId").value("testgem"));
  }
}
