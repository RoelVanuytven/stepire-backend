package be.stepire.mapservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import be.stepire.mapservice.config.MapProperties;
import be.stepire.mapservice.dto.OverpassResponse;
import be.stepire.mapservice.exception.OverpassUnavailableException;
import java.time.Duration;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Unit tests van de reserveservers: de Overpass-servers zijn nagemaakt met {@link
 * MockRestServiceServer}, er gaat niets het internet op.
 */
class OverpassClientUnitTest {

  private static final String FIRST = "https://een.example/api/interpreter";
  private static final String SECOND = "https://twee.example/api/interpreter";
  private static final String GOOD_BODY =
      "{\"elements\":[{\"type\":\"way\",\"id\":1,\"tags\":{\"name\":\"Kerkstraat\"},"
          + "\"geometry\":[{\"lat\":51.1,\"lon\":5.1},{\"lat\":51.2,\"lon\":5.2}]}]}";

  private MockRestServiceServer servers;
  private OverpassClient client;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    servers = MockRestServiceServer.bindTo(builder).build();
    MapProperties properties =
        new MapProperties(true, true, Duration.ofSeconds(5), List.of(FIRST, SECOND), List.of());
    client = new OverpassClient(builder.build(), properties);
  }

  @Test
  void testFirstServerAnswersAndSecondIsNotCalled() {
    servers
        .expect(requestTo(FIRST))
        .andExpect(method(HttpMethod.POST))
        .andExpect(content().string(Matchers.containsString("13003")))
        .andRespond(withSuccess(GOOD_BODY, MediaType.APPLICATION_JSON));

    OverpassResponse response = client.fetchMunicipality("13003");

    assertEquals(1, response.elements().size());
    assertEquals("Kerkstraat", response.elements().getFirst().tag("name"));
    servers.verify();
  }

  @Test
  void testServerErrorFallsBackToSecondServer() {
    servers.expect(requestTo(FIRST)).andRespond(withServerError());
    servers
        .expect(requestTo(SECOND))
        .andRespond(withSuccess(GOOD_BODY, MediaType.APPLICATION_JSON));

    assertEquals(1, client.fetchMunicipality("13003").elements().size());
    servers.verify();
  }

  @Test
  void testStatus200WithErrorPageFallsBackToSecondServer() {
    servers
        .expect(requestTo(FIRST))
        .andRespond(withSuccess("<html><body>runtime error</body></html>", MediaType.TEXT_HTML));
    servers
        .expect(requestTo(SECOND))
        .andRespond(withSuccess(GOOD_BODY, MediaType.APPLICATION_JSON));

    assertEquals(1, client.fetchMunicipality("13003").elements().size());
    servers.verify();
  }

  @Test
  void testStatus200WithoutElementsFallsBackToSecondServer() {
    servers
        .expect(requestTo(FIRST))
        .andRespond(withSuccess("{\"error\":\"banned\"}", MediaType.APPLICATION_JSON));
    servers
        .expect(requestTo(SECOND))
        .andRespond(withSuccess(GOOD_BODY, MediaType.APPLICATION_JSON));

    assertEquals(1, client.fetchMunicipality("13003").elements().size());
    servers.verify();
  }

  @Test
  void testTimedOutQueryWithRemarkIsNotUsable() {
    String cutOff = GOOD_BODY.replace("]}]}", "]}],\"remark\":\"runtime error: Query timed out\"}");
    servers.expect(requestTo(FIRST)).andRespond(withSuccess(cutOff, MediaType.APPLICATION_JSON));
    servers
        .expect(requestTo(SECOND))
        .andRespond(withSuccess(GOOD_BODY, MediaType.APPLICATION_JSON));

    assertEquals(1, client.fetchMunicipality("13003").elements().size());
    servers.verify();
  }

  @Test
  void testAllServersFailingThrowsWithBothServersInMessage() {
    servers.expect(requestTo(FIRST)).andRespond(withServerError());
    servers.expect(requestTo(SECOND)).andRespond(withServerError());

    OverpassUnavailableException ex =
        assertThrows(OverpassUnavailableException.class, () -> client.fetchMunicipality("13003"));

    assertTrue(ex.getMessage().contains("een.example"));
    assertTrue(ex.getMessage().contains("twee.example"));
  }

  @Test
  void testQueryAsksBoundaryDistrictsAndNamedWays() {
    String query = client.buildQuery("13025");

    assertTrue(query.contains("\"ref:INS\"=\"13025\""));
    assertTrue(query.contains("\"admin_level\"=\"9\""));
    assertTrue(query.contains("[\"highway\"][\"name\"]"));
    assertTrue(query.contains("motorway"));
  }

  @Test
  void testNextQueryStartsAtTheNextServer() {
    servers.expect(requestTo(FIRST)).andRespond(withSuccess(GOOD_BODY, MediaType.APPLICATION_JSON));
    servers
        .expect(requestTo(SECOND))
        .andRespond(withSuccess(GOOD_BODY, MediaType.APPLICATION_JSON));

    client.fetchMunicipality("13003");
    client.fetchMunicipality("13008");

    servers.verify();
  }

  @Test
  void testCatalogQueryAsksAllMunicipalitiesOfBelgiumWithTheirBox() {
    String query = client.buildCatalogQuery();

    assertTrue(query.contains("\"ISO3166-1\"=\"BE\""));
    assertTrue(query.contains("\"admin_level\"=\"8\"]"));
    assertTrue(query.contains("[\"ref:INS\"]"));
    assertTrue(query.contains("out tags bb;"));
  }

  @Test
  void testCatalogWithoutElementsFallsBackToSecondServer() {
    servers
        .expect(requestTo(FIRST))
        .andRespond(withSuccess("{\"elements\":[]}", MediaType.APPLICATION_JSON));
    servers
        .expect(requestTo(SECOND))
        .andRespond(withSuccess(GOOD_BODY, MediaType.APPLICATION_JSON));

    assertEquals(1, client.fetchCatalog().elements().size());
    servers.verify();
  }
}
