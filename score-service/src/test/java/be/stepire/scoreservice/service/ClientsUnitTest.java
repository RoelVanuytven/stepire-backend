package be.stepire.scoreservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import be.stepire.scoreservice.TestStreets;
import be.stepire.scoreservice.config.ScoreRules;
import be.stepire.scoreservice.dto.MapStreet;
import be.stepire.scoreservice.dto.PlayerSummary;
import be.stepire.scoreservice.exception.MapNotReadyException;
import be.stepire.scoreservice.exception.MapUnavailableException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Unit tests van de clients naar de map- en de auth-service, met nagemaakte services. */
class ClientsUnitTest {

  private static final String STREET_JSON =
      "[{\"streetId\":\"dorp-kerkstraat\",\"name\":\"Kerkstraat\",\"districtId\":\"dorp\","
          + "\"lengthMeters\":202,\"lines\":[[[5.17,51.17],[5.1729,51.17]]],\"ownerName\":null}]";

  @Test
  void testMapClientAsksStreetsAroundTheTrackWithMargin() {
    RestClient.Builder builder = RestClient.builder().baseUrl("http://map");
    MockRestServiceServer map = MockRestServiceServer.bindTo(builder).build();
    map.expect(
            requestTo(
                "http://map/api/internal/streets?bbox=5.16950%2C51.16950%2C5.17340%2C51.17050"))
        .andRespond(withSuccess(STREET_JSON, MediaType.APPLICATION_JSON));

    List<MapStreet> streets =
        new MapClient(builder.build())
            .streetsAround(
                new TrackCleaner(ScoreRules.defaults())
                    .clean(TestStreets.kerkstraat(TestStreets.MONDAY))
                    .segments());

    assertEquals(1, streets.size());
    assertEquals(202, streets.getFirst().lengthMeters());
    assertEquals(5.1729, streets.getFirst().lines().getFirst().get(1).get(0));
    map.verify();
  }

  @Test
  void testLongWalkIsSplitIntoTilesTheMapServiceAccepts() {
    List<String> tiles = new MapClient(RestClient.create()).tiles(5.0, 51.0, 5.2, 51.1);

    // 0,2 graden breed in stukken van 0,09 = 3 kolommen; 0,1 hoog in stukken van 0,06 = 2 rijen.
    assertEquals(6, tiles.size());
    assertEquals("5.00000,51.00000,5.09000,51.06000", tiles.getFirst());
    assertEquals("5.18000,51.06000,5.20000,51.10000", tiles.getLast());
  }

  @Test
  void testMapServiceDownGivesMapUnavailable() {
    RestClient.Builder builder = RestClient.builder().baseUrl("http://map");
    MockRestServiceServer map = MockRestServiceServer.bindTo(builder).build();
    map.expect(
            once(), requestTo(org.hamcrest.Matchers.startsWith("http://map/api/internal/streets")))
        .andRespond(withServerError());
    MapClient client = new MapClient(builder.build());
    var segments =
        new TrackCleaner(ScoreRules.defaults())
            .clean(TestStreets.kerkstraat(TestStreets.MONDAY))
            .segments();

    assertThrows(MapUnavailableException.class, () -> client.streetsAround(segments));
  }

  @Test
  void testIncompleteMapMakesScoringWait() {
    RestClient.Builder builder = RestClient.builder().baseUrl("http://map");
    MockRestServiceServer map = MockRestServiceServer.bindTo(builder).build();
    map.expect(
            once(), requestTo(org.hamcrest.Matchers.startsWith("http://map/api/internal/streets")))
        .andRespond(
            withSuccess(STREET_JSON, MediaType.APPLICATION_JSON).header("X-Map-Complete", "false"));
    MapClient client = new MapClient(builder.build());
    var segments =
        new TrackCleaner(ScoreRules.defaults())
            .clean(TestStreets.kerkstraat(TestStreets.MONDAY))
            .segments();

    assertThrows(MapNotReadyException.class, () -> client.streetsAround(segments));
  }

  @Test
  void testCompleteHeaderLetsScoringGoOn() {
    RestClient.Builder builder = RestClient.builder().baseUrl("http://map");
    MockRestServiceServer map = MockRestServiceServer.bindTo(builder).build();
    map.expect(
            once(), requestTo(org.hamcrest.Matchers.startsWith("http://map/api/internal/streets")))
        .andRespond(
            withSuccess(STREET_JSON, MediaType.APPLICATION_JSON).header("X-Map-Complete", "true"));
    var segments =
        new TrackCleaner(ScoreRules.defaults())
            .clean(TestStreets.kerkstraat(TestStreets.MONDAY))
            .segments();

    assertEquals(1, new MapClient(builder.build()).streetsAround(segments).size());
  }

  @Test
  void testStreetsInForTheTreasureIgnoresAnIncompleteMap() {
    RestClient.Builder builder = RestClient.builder().baseUrl("http://map");
    MockRestServiceServer map = MockRestServiceServer.bindTo(builder).build();
    map.expect(
            once(), requestTo(org.hamcrest.Matchers.startsWith("http://map/api/internal/streets")))
        .andRespond(
            withSuccess(STREET_JSON, MediaType.APPLICATION_JSON).header("X-Map-Complete", "false"));

    assertEquals(1, new MapClient(builder.build()).streetsIn(5.16, 51.16, 5.18, 51.18).size());
  }

  @Test
  void testPlayerClientCachesAndSurvivesAuthServiceBeingDown() {
    RestClient.Builder builder = RestClient.builder().baseUrl("http://auth");
    MockRestServiceServer auth = MockRestServiceServer.bindTo(builder).build();
    auth.expect(once(), requestTo("http://auth/api/internal/players/lookup"))
        .andExpect(jsonPath("$.playerIds[0]").value("a"))
        .andRespond(
            withSuccess(
                "[{\"playerId\":\"a\",\"playerName\":\"StapGraaf42\",\"color\":\"#C4552D\"}]",
                MediaType.APPLICATION_JSON));
    auth.expect(once(), requestTo("http://auth/api/internal/players/lookup"))
        .andRespond(withServerError());
    PlayerClient client =
        new PlayerClient(
            builder.build(), Clock.fixed(Instant.parse("2026-12-14T09:00:00Z"), ZoneOffset.UTC));

    Map<String, PlayerSummary> first = client.lookup(List.of("a", "a"));
    Map<String, PlayerSummary> second = client.lookup(List.of("a", "b"));

    assertEquals("StapGraaf42", first.get("a").playerName());
    // "a" komt uit de cache; "b" kon niet opgehaald worden en ontbreekt.
    assertEquals("#C4552D", second.get("a").color());
    assertTrue(!second.containsKey("b"));
    auth.verify();
  }
}
