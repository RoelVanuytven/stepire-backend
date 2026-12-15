package be.stepire.apigateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Integratietest van de snelheidsgrenzen (rate limiting) met een echte Redis. De grenzen zijn hier
 * heel klein gezet, zodat een paar verzoeken volstaan: 3 per speler en 2 per IP-adres. Een verzoek
 * kost 10 tokens en er komt maar 1 token per seconde bij, zodat een trage test niet per ongeluk een
 * extra verzoek krijgt.
 */
@TestPropertySource(
    properties = {
      "stepire.rate-limit.player.replenish-rate=1",
      "stepire.rate-limit.player.burst-capacity=30",
      "stepire.rate-limit.player.requested-tokens=10",
      "stepire.rate-limit.open.replenish-rate=1",
      "stepire.rate-limit.open.burst-capacity=20",
      "stepire.rate-limit.open.requested-tokens=10"
    })
class RateLimitIT extends AbstractGatewayIT {

  private static final String PLAYER_A = "aaaaaaaa-0000-0000-0000-000000000001";
  private static final String PLAYER_B = "bbbbbbbb-0000-0000-0000-000000000002";

  @Test
  void testOpenPathGives429InFixedFormAfterTheLimitPerIp() {
    statusFromIp("10.0.0.1").expectStatus().isOk();
    statusFromIp("10.0.0.1").expectStatus().isOk();
    STUB.reset();

    statusFromIp("10.0.0.1")
        .expectStatus()
        .isEqualTo(429)
        .expectHeader()
        .exists("X-RateLimit-Remaining")
        .expectBody()
        .jsonPath("$.status")
        .isEqualTo(429)
        .jsonPath("$.code")
        .isEqualTo("TOO_MANY_REQUESTS")
        .jsonPath("$.message")
        .isNotEmpty()
        .jsonPath("$.time")
        .isNotEmpty();
    assertNull(STUB.lastPath(), "een geweigerd verzoek mag de service niet bereiken");
  }

  @Test
  void testEveryIpAddressHasItsOwnLimit() {
    statusFromIp("10.0.0.1").expectStatus().isOk();
    statusFromIp("10.0.0.1").expectStatus().isOk();
    statusFromIp("10.0.0.1").expectStatus().isEqualTo(429);

    statusFromIp("10.0.0.2").expectStatus().isOk();
  }

  @Test
  void testPlayerGets429AfterTheLimitAcrossAllPaths() {
    String token = token(PLAYER_A);

    getWithToken("/players/me", token).expectStatus().isOk();
    getWithToken("/map/municipalities", token).expectStatus().isOk();
    getWithToken("/walks", token).expectStatus().isOk();

    getWithToken("/groups", token)
        .expectStatus()
        .isEqualTo(429)
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("TOO_MANY_REQUESTS");
  }

  @Test
  void testOtherPlayerIsNotSlowedDownByTheFirst() {
    String tokenA = token(PLAYER_A);
    for (int i = 0; i < 3; i++) {
      getWithToken("/players/me", tokenA).expectStatus().isOk();
    }
    getWithToken("/players/me", tokenA).expectStatus().isEqualTo(429);

    getWithToken("/players/me", token(PLAYER_B)).expectStatus().isOk();
    assertEquals(PLAYER_B, STUB.lastPlayerId());
  }

  @Test
  void testAllowedRequestShowsHowManyAreLeft() {
    getWithToken("/players/me", token(PLAYER_A))
        .expectStatus()
        .isOk()
        .expectHeader()
        .valueEquals("X-RateLimit-Remaining", "20")
        .expectHeader()
        .valueEquals("X-RateLimit-Burst-Capacity", "30");
  }

  private WebTestClient.ResponseSpec statusFromIp(String ip) {
    return webTestClient.get().uri("/auth/status").header("X-Forwarded-For", ip).exchange();
  }

  private WebTestClient.ResponseSpec getWithToken(String path, String token) {
    return webTestClient
        .get()
        .uri(path)
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
        .exchange();
  }

  private static String token(String playerId) {
    return TestTokens.create(TestTokens.SECRET, playerId, Instant.now().plusSeconds(3600));
  }
}
