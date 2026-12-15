package be.stepire.mapservice.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.mapservice.AbstractIT;
import be.stepire.mapservice.TestFixtures;
import be.stepire.mapservice.service.MapDataLoader;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Integratietest van de lusplanner: vrije lengte en puntendoel (sinds 0.15.0). */
class LoopControllerIT extends AbstractIT {

  @Autowired private MapDataLoader loader;

  private void loadTestgem() {
    when(overpassClient.fetchMunicipality("99999")).thenReturn(TestFixtures.overpassResponse());
    loader.load(TestFixtures.TESTGEM);
  }

  @Test
  void testLoopsTakeAFreeLengthOrAPointsGoal() throws Exception {
    loadTestgem();

    mockMvc
        .perform(
            get("/api/map/loops")
                .header("X-Player-Id", "speler-1")
                .param("lat", "51.15")
                .param("lon", "5.03")
                .param("km", "2.7"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isArray());
    mockMvc
        .perform(
            get("/api/map/loops")
                .header("X-Player-Id", "speler-1")
                .param("lat", "51.15")
                .param("lon", "5.03")
                .param("minPoints", "300"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isArray());
    mockMvc
        .perform(
            get("/api/map/loops")
                .header("X-Player-Id", "speler-1")
                .param("lat", "51.15")
                .param("lon", "5.03")
                .param("km", "3")
                .param("minPoints", "300"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    mockMvc
        .perform(
            get("/api/map/loops")
                .header("X-Player-Id", "speler-1")
                .param("lat", "51.15")
                .param("lon", "5.03")
                .param("minPoints", "5"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
  }
}
