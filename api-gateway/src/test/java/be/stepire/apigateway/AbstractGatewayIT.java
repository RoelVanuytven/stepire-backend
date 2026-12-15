package be.stepire.apigateway;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Basis voor de integratietests van de gateway: de echte gateway op een vrije poort, een echte
 * Redis (snelheidsgrenzen) en één nagemaakte service ({@link DownstreamStub}) achter alle routes.
 * De beheerpoort (normaal 9083) krijgt ook een vrije poort. Elke test begint met een lege Redis,
 * dus met volle "emmers".
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {"stepire.jwt.secret=" + TestTokens.SECRET, "management.server.port=0"})
@AutoConfigureWebTestClient
@AutoConfigureMetrics
@Import(TestcontainersConfiguration.class)
abstract class AbstractGatewayIT {

  /** Nagemaakte service achter alle routes; onthoudt het laatste verzoek. */
  protected static final DownstreamStub STUB = new DownstreamStub();

  @Autowired protected WebTestClient webTestClient;
  @Autowired private ReactiveRedisConnectionFactory redisConnectionFactory;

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
  void resetStubAndRedis() {
    STUB.reset();
    redisConnectionFactory.getReactiveConnection().serverCommands().flushAll().block();
  }
}
