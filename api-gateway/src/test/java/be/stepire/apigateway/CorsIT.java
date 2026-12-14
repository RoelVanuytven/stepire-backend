package be.stepire.apigateway;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Controleert de CORS-regels van de gateway: een browser stuurt eerst een OPTIONS-verzoek
 * (preflight) en mag pas verder als de gateway het adres van de web-app toelaat.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "stepire.jwt.secret=" + TestTokens.SECRET)
@AutoConfigureWebTestClient
class CorsIT {

  @Autowired private WebTestClient webTestClient;

  @Test
  void testPreflightFromLocalhostIsAllowed() {
    webTestClient
        .options()
        .uri("/auth/status")
        .header(HttpHeaders.ORIGIN, "http://localhost:5000")
        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
        .exchange()
        .expectStatus()
        .isOk()
        .expectHeader()
        .valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5000");
  }

  @Test
  void testSameOriginPostBehindHttpsProxyIsNotTreatedAsCrossOrigin() {
    // Zoals op de server: Caddy ontvangt https en stuurt door via http met X-Forwarded-headers.
    // De browser stuurt bij een POST altijd een Origin mee, ook naar het eigen adres.
    webTestClient
        .post()
        .uri("/auth/login")
        .header(HttpHeaders.ORIGIN, "https://stepire.example")
        .header("X-Forwarded-Proto", "https")
        .header("X-Forwarded-Host", "stepire.example")
        .exchange()
        .expectStatus()
        .value(status -> assertNotEquals(403, status));
  }

  @Test
  void testPreflightFromUnknownOriginIsRefused() {
    webTestClient
        .options()
        .uri("/auth/status")
        .header(HttpHeaders.ORIGIN, "https://kwaadaardig.example")
        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
        .exchange()
        .expectStatus()
        .isForbidden();
  }
}
