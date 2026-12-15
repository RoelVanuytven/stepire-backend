package be.stepire.apigateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Integratietest van de beveiliging op de gateway: welke paden zijn open, wanneer wordt een token
 * geweigerd, en krijgt de service de juiste {@code X-Player-Id}? De services achter de gateway zijn
 * nagemaakt met {@link DownstreamStub}.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "stepire.jwt.secret=" + TestTokens.SECRET)
@AutoConfigureWebTestClient
class GatewaySecurityIT {

  private static final String PLAYER_ID = "11111111-2222-3333-4444-555555555555";
  private static final DownstreamStub STUB = new DownstreamStub();

  @Autowired private WebTestClient webTestClient;

  @DynamicPropertySource
  static void pointRoutesToStub(DynamicPropertyRegistry registry) {
    registry.add("AUTH_SERVICE_BASEURL", () -> "localhost:" + STUB.port());
    registry.add("MAP_SERVICE_BASEURL", () -> "localhost:" + STUB.port());
    registry.add("WALK_SERVICE_BASEURL", () -> "localhost:" + STUB.port());
    registry.add("SCORE_SERVICE_BASEURL", () -> "localhost:" + STUB.port());
    registry.add("WEATHER_SERVICE_BASEURL", () -> "localhost:" + STUB.port());
    registry.add("GROUP_SERVICE_BASEURL", () -> "localhost:" + STUB.port());
  }

  @BeforeEach
  void resetStub() {
    STUB.reset();
  }

  @Test
  void testProtectedPathWithoutTokenReturns401InFixedForm() {
    webTestClient
        .get()
        .uri("/players/me")
        .exchange()
        .expectStatus()
        .isUnauthorized()
        .expectBody()
        .jsonPath("$.status")
        .isEqualTo(401)
        .jsonPath("$.code")
        .isEqualTo("UNAUTHORIZED");
    assertNull(STUB.lastPath());
  }

  @Test
  void testTokenSignedWithOtherSecretReturns401() {
    String token =
        TestTokens.create(
            "een-heel-ander-geheim-van-32-tekens-of-meer",
            PLAYER_ID,
            Instant.now().plusSeconds(3600));

    getWithToken("/players/me", token).expectStatus().isUnauthorized();
    assertNull(STUB.lastPath());
  }

  @Test
  void testExpiredTokenReturns401() {
    String token = TestTokens.create(TestTokens.SECRET, PLAYER_ID, Instant.now().minusSeconds(600));

    getWithToken("/players/me", token).expectStatus().isUnauthorized();
    assertNull(STUB.lastPath());
  }

  @Test
  void testValidTokenIsForwardedWithPlayerId() {
    String token = TestTokens.create(TestTokens.SECRET, PLAYER_ID, Instant.now().plusSeconds(3600));

    getWithToken("/players/me", token).expectStatus().isOk();

    assertEquals("/api/players/me", STUB.lastPath());
    assertEquals(PLAYER_ID, STUB.lastPlayerId());
  }

  @Test
  void testSpoofedPlayerIdHeaderIsReplacedByTheOneFromTheToken() {
    String token = TestTokens.create(TestTokens.SECRET, PLAYER_ID, Instant.now().plusSeconds(3600));

    webTestClient
        .get()
        .uri("/players/me")
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
        .header("X-Player-Id", "iemand-anders")
        .exchange()
        .expectStatus()
        .isOk();

    assertEquals(PLAYER_ID, STUB.lastPlayerId());
  }

  @Test
  void testOpenPathWorksWithoutTokenAndDropsSpoofedPlayerId() {
    webTestClient
        .get()
        .uri("/auth/status")
        .header("X-Player-Id", "iemand-anders")
        .exchange()
        .expectStatus()
        .isOk();

    assertEquals("/api/auth/status", STUB.lastPath());
    assertNull(STUB.lastPlayerId());
  }

  @Test
  void testMapPathWithoutTokenReturns401() {
    webTestClient.get().uri("/map/municipalities").exchange().expectStatus().isUnauthorized();

    assertNull(STUB.lastPath());
  }

  @Test
  void testMapPathWithTokenIsForwardedToMapServiceWithItsParameters() {
    String token = TestTokens.create(TestTokens.SECRET, PLAYER_ID, Instant.now().plusSeconds(3600));

    getWithToken("/map/streets?bbox=5.10,51.15,5.12,51.16", token).expectStatus().isOk();

    assertEquals("/api/map/streets", STUB.lastPath());
    assertEquals("bbox=5.10,51.15,5.12,51.16", STUB.lastQuery());
    assertEquals(PLAYER_ID, STUB.lastPlayerId());
  }

  @Test
  void testWalksWithTokenAreForwardedToWalkService() {
    String token = TestTokens.create(TestTokens.SECRET, PLAYER_ID, Instant.now().plusSeconds(3600));

    getWithToken("/walks?sort=points", token).expectStatus().isOk();
    assertEquals("/api/walks", STUB.lastPath());
    assertEquals("sort=points", STUB.lastQuery());
    assertEquals(PLAYER_ID, STUB.lastPlayerId());

    getWithToken("/walks/abc-123", token).expectStatus().isOk();
    assertEquals("/api/walks/abc-123", STUB.lastPath());
  }

  @Test
  void testWalksWithoutTokenReturns401() {
    webTestClient.get().uri("/walks").exchange().expectStatus().isUnauthorized();

    assertNull(STUB.lastPath());
  }

  @Test
  void testRankingsWithTokenAreForwardedToScoreService() {
    String token = TestTokens.create(TestTokens.SECRET, PLAYER_ID, Instant.now().plusSeconds(3600));

    getWithToken("/rankings/district/balen-olmen?type=points&q=stap", token).expectStatus().isOk();

    assertEquals("/api/rankings/district/balen-olmen", STUB.lastPath());
    assertEquals("type=points&q=stap", STUB.lastQuery());
    assertEquals(PLAYER_ID, STUB.lastPlayerId());
  }

  @Test
  void testRankingsWithoutTokenReturns401() {
    webTestClient
        .get()
        .uri("/rankings/municipality/balen")
        .exchange()
        .expectStatus()
        .isUnauthorized();

    assertNull(STUB.lastPath());
  }

  @Test
  void testWeatherWithTokenIsForwardedAndWithoutTokenRefused() {
    String token = TestTokens.create(TestTokens.SECRET, PLAYER_ID, Instant.now().plusSeconds(3600));

    getWithToken("/weather/bonus?lat=51.17&lon=5.17", token).expectStatus().isOk();
    assertEquals("/api/weather/bonus", STUB.lastPath());
    assertEquals("lat=51.17&lon=5.17", STUB.lastQuery());

    STUB.reset();
    webTestClient
        .get()
        .uri("/weather/bonus?lat=1&lon=1")
        .exchange()
        .expectStatus()
        .isUnauthorized();
    assertNull(STUB.lastPath());
  }

  @Test
  void testGroupsWithTokenAreForwardedToGroupService() {
    String token = TestTokens.create(TestTokens.SECRET, PLAYER_ID, Instant.now().plusSeconds(3600));

    getWithToken("/groups?q=chiro&mine=true", token).expectStatus().isOk();
    assertEquals("/api/groups", STUB.lastPath());
    assertEquals("q=chiro&mine=true", STUB.lastQuery());
    assertEquals(PLAYER_ID, STUB.lastPlayerId());

    getWithToken("/groups/g-1", token).expectStatus().isOk();
    assertEquals("/api/groups/g-1", STUB.lastPath());
  }

  @Test
  void testInternalPathsAreNeverForwarded() {
    String token = TestTokens.create(TestTokens.SECRET, PLAYER_ID, Instant.now().plusSeconds(3600));

    getWithToken("/api/internal/players/" + PLAYER_ID + "/totals", token)
        .expectStatus()
        .isNotFound();
    assertNull(STUB.lastPath());
  }

  private WebTestClient.ResponseSpec getWithToken(String path, String token) {
    return webTestClient
        .get()
        .uri(path)
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
        .exchange();
  }
}
