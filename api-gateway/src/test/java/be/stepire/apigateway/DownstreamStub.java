package be.stepire.apigateway;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * Nagemaakte auth-service voor de tests van de gateway: een heel kleine webserver die elk verzoek
 * met 200 beantwoordt en onthoudt welk pad en welke {@code X-Player-Id} hij kreeg.
 */
final class DownstreamStub {

  private final HttpServer server;
  private volatile String lastPath;
  private volatile String lastPlayerId;

  DownstreamStub() {
    try {
      server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
    } catch (IOException ex) {
      throw new IllegalStateException("Kan de nagemaakte service niet starten", ex);
    }
    server.createContext(
        "/",
        exchange -> {
          lastPath = exchange.getRequestURI().getPath();
          lastPlayerId = exchange.getRequestHeaders().getFirst("X-Player-Id");
          byte[] body = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
          exchange.getResponseHeaders().add("Content-Type", "application/json");
          exchange.sendResponseHeaders(200, body.length);
          try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
          }
        });
    server.start();
  }

  int port() {
    return server.getAddress().getPort();
  }

  String lastPath() {
    return lastPath;
  }

  String lastPlayerId() {
    return lastPlayerId;
  }

  void reset() {
    lastPath = null;
    lastPlayerId = null;
  }
}
