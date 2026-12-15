package be.stepire.apigateway.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.client.HttpClientErrorException;
import reactor.test.StepVerifier;

/** Unit tests van de 429 in de vaste foutvorm. */
class TooManyRequestsHandlerUnitTest {

  private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

  private final TooManyRequestsHandler handler =
      new TooManyRequestsHandler(new ErrorResponseWriter(Clock.fixed(NOW, ZoneOffset.UTC)));

  @Test
  void testRateLimitErrorBecomes429InFixedForm() {
    // Arrange
    MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/x"));
    exchange.getResponse().getHeaders().add("X-RateLimit-Remaining", "0");
    HttpClientErrorException error =
        HttpClientErrorException.create(
            HttpStatus.TOO_MANY_REQUESTS, "Too Many Requests", new HttpHeaders(), null, null);

    // Act
    handler.handle(exchange, error).block();

    // Assert
    assertEquals(HttpStatus.TOO_MANY_REQUESTS, exchange.getResponse().getStatusCode());
    assertEquals(MediaType.APPLICATION_JSON, exchange.getResponse().getHeaders().getContentType());
    assertEquals("0", exchange.getResponse().getHeaders().getFirst("X-RateLimit-Remaining"));
    assertEquals(
        "{\"status\":429,\"code\":\"TOO_MANY_REQUESTS\",\"message\":\""
            + TooManyRequestsHandler.MESSAGE
            + "\",\"time\":\"2026-12-15T10:00:00Z\"}",
        exchange.getResponse().getBodyAsString().block());
  }

  @Test
  void testOtherErrorsAreLeftToTheDefaultHandler() {
    MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/x"));
    IllegalStateException other = new IllegalStateException("iets anders");

    StepVerifier.create(handler.handle(exchange, other))
        .expectErrorMatches(e -> e == other)
        .verify();

    assertNull(exchange.getResponse().getStatusCode());
  }

  @Test
  void testOtherClientErrorIsNotTurnedInto429() {
    MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/x"));
    HttpClientErrorException notFound =
        HttpClientErrorException.create(
            HttpStatus.NOT_FOUND, "Not Found", new HttpHeaders(), null, null);

    StepVerifier.create(handler.handle(exchange, notFound))
        .expectErrorMatches(e -> e == notFound)
        .verify();
  }
}
