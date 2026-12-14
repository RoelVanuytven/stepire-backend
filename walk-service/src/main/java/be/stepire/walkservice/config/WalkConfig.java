package be.stepire.walkservice.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestClient;

/** Zet de instellingen, de geplande taak en de HTTP-client naar de score-service klaar. */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(WalkProperties.class)
public class WalkConfig {

  /**
   * HTTP-client naar de score-service. Die praat enkel binnen het interne netwerk: de gateway
   * stuurt {@code /api/internal/**} nooit door.
   *
   * @param properties instellingen met het adres en de wachttijd
   * @return de client
   */
  @Bean
  public RestClient scoreRestClient(WalkProperties properties) {
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(properties.scoreTimeout());
    return RestClient.builder()
        .requestFactory(factory)
        .baseUrl(properties.scoreServiceUrl())
        .build();
  }
}
