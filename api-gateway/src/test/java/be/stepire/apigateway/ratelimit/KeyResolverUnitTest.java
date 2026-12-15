package be.stepire.apigateway.ratelimit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.InetSocketAddress;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

/** Unit tests van de sleutels voor de snelheidsgrenzen: per speler en per IP-adres. */
class KeyResolverUnitTest {

  private final IpKeyResolver ipKeyResolver = new IpKeyResolver();
  private final PlayerKeyResolver playerKeyResolver = new PlayerKeyResolver(ipKeyResolver);

  @Test
  void testIpKeyUsesTheRemoteAddress() {
    // Arrange
    MockServerWebExchange exchange = exchange(MockServerHttpRequest.get("/auth/status"));

    // Act
    String key = ipKeyResolver.resolve(exchange).block();

    // Assert
    assertEquals("ip:203.0.113.7", key);
  }

  @Test
  void testPlayerKeyUsesThePlayerIdSetByTheGateway() {
    MockServerWebExchange exchange =
        exchange(MockServerHttpRequest.get("/walks").header("X-Player-Id", "speler-1"));

    String key = playerKeyResolver.resolve(exchange).block();

    assertEquals("player:speler-1", key);
  }

  @Test
  void testPlayerKeyFallsBackToIpWithoutPlayer() {
    MockServerWebExchange exchange = exchange(MockServerHttpRequest.get("/walks"));

    String key = playerKeyResolver.resolve(exchange).block();

    assertEquals("ip:203.0.113.7", key);
  }

  @Test
  void testBlankPlayerIdIsNotTrusted() {
    MockServerWebExchange exchange =
        exchange(MockServerHttpRequest.get("/walks").header("X-Player-Id", " "));

    String key = playerKeyResolver.resolve(exchange).block();

    assertEquals("ip:203.0.113.7", key);
  }

  private static MockServerWebExchange exchange(MockServerHttpRequest.BaseBuilder<?> request) {
    return MockServerWebExchange.from(
        request.remoteAddress(new InetSocketAddress("203.0.113.7", 50000)).build());
  }
}
