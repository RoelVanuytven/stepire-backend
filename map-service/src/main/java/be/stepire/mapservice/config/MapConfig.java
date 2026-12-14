package be.stepire.mapservice.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestClient;

/**
 * Zet de instellingen ({@link MapProperties}), de geplande taken en de HTTP-client voor Overpass
 * klaar.
 */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(MapProperties.class)
public class MapConfig {

  /** Overpass vraagt dat elke toepassing zegt wie ze is. */
  static final String USER_AGENT =
      "Stepire/0.1 (schoolproject; https://github.com/RoelVanuytven/stepire-backend)";

  /**
   * HTTP-client voor de Overpass-servers, met een ruime wachttijd: een hele gemeente opvragen kan
   * een minuut duren.
   *
   * @param properties instellingen met de wachttijd
   * @return de client
   */
  @Bean
  public RestClient overpassRestClient(MapProperties properties) {
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(properties.overpassTimeout());
    return RestClient.builder()
        .requestFactory(factory)
        .defaultHeader(HttpHeaders.USER_AGENT, USER_AGENT)
        .build();
  }
}
