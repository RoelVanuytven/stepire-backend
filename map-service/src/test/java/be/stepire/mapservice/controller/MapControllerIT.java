package be.stepire.mapservice.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import be.stepire.mapservice.AbstractIT;
import be.stepire.mapservice.TestFixtures;
import be.stepire.mapservice.dto.OwnerInfo;
import be.stepire.mapservice.service.MapDataLoader;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Integratietest van de endpoints van de kaart, op de ingeladen testgemeente. */
class MapControllerIT extends AbstractIT {

  @Autowired private MapDataLoader loader;

  private void loadTestgem() {
    when(overpassClient.fetchMunicipality("99999")).thenReturn(TestFixtures.overpassResponse());
    loader.load(TestFixtures.TESTGEM);
  }

  @Test
  void testMunicipalitiesIsEmptyBeforeLoading() throws Exception {
    mockMvc
        .perform(get("/api/map/municipalities"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(0)));
  }

  @Test
  void testMunicipalitiesReturnsLoadedMunicipalityWithDistrictsByName() throws Exception {
    loadTestgem();

    mockMvc
        .perform(get("/api/map/municipalities"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].municipalityId").value("testgem"))
        .andExpect(jsonPath("$[0].name").value("Testgem"))
        .andExpect(jsonPath("$[0].center[0]").value(5.1))
        .andExpect(jsonPath("$[0].center[1]").value(51.15))
        .andExpect(jsonPath("$[0].totalLengthMeters").isNumber())
        .andExpect(jsonPath("$[0].districts", hasSize(2)))
        .andExpect(jsonPath("$[0].districts[0].districtId").value("testgem-oostdorp"))
        .andExpect(jsonPath("$[0].districts[0].name").value("Oostdorp"))
        .andExpect(jsonPath("$[0].districts[1].name").value("Westdorp"));
  }

  @Test
  void testStreetsReturnsOnlyStreetsTouchingTheArea() throws Exception {
    loadTestgem();

    mockMvc
        .perform(get("/api/map/streets").param("bbox", "5.01,51.14,5.05,51.17"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].streetId").value("testgem-westdorp-kerkstraat"))
        .andExpect(jsonPath("$[0].name").value("Kerkstraat"))
        .andExpect(jsonPath("$[0].districtId").value("testgem-westdorp"))
        .andExpect(jsonPath("$[0].municipalityId").value("testgem"))
        .andExpect(jsonPath("$[0].lengthMeters").isNumber())
        .andExpect(jsonPath("$[0].lines", hasSize(2)))
        .andExpect(jsonPath("$[0].lines[0][0][0]").value(5.02))
        .andExpect(jsonPath("$[0].lines[0][0][1]").value(51.15))
        .andExpect(jsonPath("$[0].ownerName").value(nullValue()))
        .andExpect(jsonPath("$[0].ownerColor").value(nullValue()));
  }

  @Test
  void testStreetsAreSortedByName() throws Exception {
    loadTestgem();

    mockMvc
        .perform(get("/api/map/streets").param("bbox", "5.105,51.11,5.20,51.17"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].name").value("Kerkstraat"))
        .andExpect(jsonPath("$[1].name").value("Molenweg"));
  }

  @Test
  void testStreetsInEmptyAreaReturnsEmptyList() throws Exception {
    loadTestgem();

    mockMvc
        .perform(get("/api/map/streets").param("bbox", "4.00,50.00,4.05,50.05"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(0)));
  }

  @Test
  void testStreetsWithoutBboxReturns400InFixedForm() throws Exception {
    mockMvc
        .perform(get("/api/map/streets"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.code").value("INVALID_BBOX"))
        .andExpect(jsonPath("$.message").isNotEmpty())
        .andExpect(jsonPath("$.time").isNotEmpty());
  }

  @Test
  void testStreetsWithUnreadableBboxReturns400() throws Exception {
    mockMvc
        .perform(get("/api/map/streets").param("bbox", "links,onder,rechts,boven"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_BBOX"));
  }

  @Test
  void testStreetsWithTooLargeAreaReturns400() throws Exception {
    mockMvc
        .perform(get("/api/map/streets").param("bbox", "4.0,50.0,6.0,52.0"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BBOX_TOO_LARGE"));
  }

  @Test
  void testPostOnStreetsReturns405() throws Exception {
    mockMvc
        .perform(post("/api/map/streets"))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
  }

  @Test
  void testUnknownPathReturns404() throws Exception {
    mockMvc
        .perform(get("/api/map/bestaat-niet"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void testStreetsShowOwnerFromScoreService() throws Exception {
    loadTestgem();
    when(ownerClient.owners(any()))
        .thenReturn(
            Map.of(
                "testgem-westdorp-kerkstraat",
                new OwnerInfo("testgem-westdorp-kerkstraat", "StapGraaf42", "#C4552D")));

    mockMvc
        .perform(get("/api/map/streets").param("bbox", "5.01,51.14,5.05,51.17"))
        .andExpect(jsonPath("$[0].ownerName").value("StapGraaf42"))
        .andExpect(jsonPath("$[0].ownerColor").value("#C4552D"));
  }

  @Test
  void testInternalStreetsHaveLinesButNoOwners() throws Exception {
    loadTestgem();

    mockMvc
        .perform(get("/api/internal/streets").param("bbox", "5.01,51.14,5.05,51.17"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].lengthMeters").isNumber())
        .andExpect(jsonPath("$[0].lines", hasSize(2)))
        .andExpect(jsonPath("$[0].municipalityId").value("testgem"))
        .andExpect(jsonPath("$[0].ownerName").value(nullValue()));
    verifyNoInteractions(ownerClient);
  }

  @Test
  void testLoopsNeedAPlayerAndValidInput() throws Exception {
    loadTestgem();

    mockMvc
        .perform(
            get("/api/map/loops")
                .header("X-Player-Id", "speler-1")
                .param("lat", "51.15")
                .param("lon", "5.03")
                .param("km", "2"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isArray());
    mockMvc
        .perform(
            get("/api/map/loops")
                .header("X-Player-Id", "speler-1")
                .param("lat", "51.15")
                .param("lon", "5.03")
                .param("km", "50"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    mockMvc
        .perform(get("/api/map/loops").param("lat", "51.15").param("lon", "5.03"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void testAllStreetsOfAMunicipalityForOffline() throws Exception {
    loadTestgem();

    mockMvc
        .perform(get("/api/map/municipalities/testgem/streets"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].municipalityId").value("testgem"))
        .andExpect(jsonPath("$[0].lines").isArray());
    mockMvc
        .perform(get("/api/map/municipalities/onbekend/streets"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("MUNICIPALITY_NOT_FOUND"));
  }

  @Test
  void testStreetsHaveAnEtagAndAnswer304WhenNothingChanged() throws Exception {
    loadTestgem();
    String etag =
        mockMvc
            .perform(get("/api/map/streets").param("bbox", "5.01,51.14,5.05,51.17"))
            .andExpect(status().isOk())
            .andExpect(header().exists("ETag"))
            .andReturn()
            .getResponse()
            .getHeader("ETag");

    mockMvc
        .perform(
            get("/api/map/streets")
                .param("bbox", "5.01,51.14,5.05,51.17")
                .header("If-None-Match", etag))
        .andExpect(status().isNotModified())
        .andExpect(header().exists("X-Map-Complete"));
    mockMvc
        .perform(get("/api/map/municipalities").header("If-None-Match", "\"oud\""))
        .andExpect(status().isOk())
        .andExpect(header().exists("ETag"));
  }
}
