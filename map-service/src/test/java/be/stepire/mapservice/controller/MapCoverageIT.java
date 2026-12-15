package be.stepire.mapservice.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.mapservice.AbstractIT;
import be.stepire.mapservice.TestFixtures;
import be.stepire.mapservice.model.Municipality;
import be.stepire.mapservice.service.MapDataLoader;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Integratietest van heel België (0.17.0): de header {@code X-Map-Complete} en gemeenten die nog in
 * de wachtrij staan.
 */
class MapCoverageIT extends AbstractIT {

  @Autowired private MapDataLoader loader;

  private void loadTestgem() {
    when(overpassClient.fetchMunicipality("99999")).thenReturn(TestFixtures.overpassResponse());
    loader.load(TestFixtures.TESTGEM);
  }

  @Test
  void testStreetsSayTheMapIsCompleteWhenNothingWaits() throws Exception {
    loadTestgem();

    mockMvc
        .perform(get("/api/map/streets").param("bbox", "5.01,51.14,5.05,51.17"))
        .andExpect(status().isOk())
        .andExpect(header().string("X-Map-Complete", "true"));
  }

  @Test
  void testWaitingMunicipalityMakesTheAreaIncompleteAndGoesFirst() throws Exception {
    loadTestgem();
    municipalityRepository.save(
        Municipality.builder()
            .id("buurgem")
            .name("Buurgem")
            .nisCode("99998")
            .minLon(5.2)
            .minLat(51.1)
            .maxLon(5.4)
            .maxLat(51.2)
            .centerLon(5.3)
            .centerLat(51.15)
            .build());

    mockMvc
        .perform(get("/api/internal/streets").param("bbox", "5.15,51.14,5.25,51.17"))
        .andExpect(status().isOk())
        .andExpect(header().string("X-Map-Complete", "false"));

    assertNotNull(municipalityRepository.findById("buurgem").orElseThrow().getRequestedAt());
    mockMvc
        .perform(get("/api/map/municipalities"))
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].municipalityId").value("buurgem"))
        .andExpect(jsonPath("$[0].loaded").value(false))
        .andExpect(jsonPath("$[0].bounds[2]").value(5.4))
        .andExpect(jsonPath("$[1].loaded").value(true));
  }
}
