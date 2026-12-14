package be.stepire.apigateway;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteLocator;

/** Controleert dat de gateway start en de routes uit application.yml geladen zijn. */
@SpringBootTest(properties = "stepire.jwt.secret=" + TestTokens.SECRET)
class ApiGatewayApplicationTests {

  @Autowired private RouteLocator routeLocator;

  @Test
  void testAuthRouteIsLoaded() {
    Boolean hasAuthRoute =
        routeLocator.getRoutes().any(route -> route.getId().equals("auth-service")).block();

    assertTrue(Boolean.TRUE.equals(hasAuthRoute));
  }

  @Test
  void testPlayersRouteIsLoaded() {
    Boolean hasPlayersRoute =
        routeLocator.getRoutes().any(route -> route.getId().equals("auth-service-players")).block();

    assertTrue(Boolean.TRUE.equals(hasPlayersRoute));
  }
}
