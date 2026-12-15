package be.stepire.walkservice.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestClient;

/**
 * Zet de instellingen, de geplande taak en de HTTP-clients naar de score- en weather-service klaar.
 */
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
    return client(properties.scoreServiceUrl(), properties.scoreTimeout());
  }

  /**
   * HTTP-client naar de weather-service (weerbonus van een wandeling).
   *
   * @param properties instellingen met het adres en de wachttijd
   * @return de client
   */
  @Bean
  public RestClient weatherRestClient(WalkProperties properties) {
    return client(properties.weatherServiceUrl(), properties.weatherTimeout());
  }

  /**
   * Client naar de group-service (aanwezigheid bij een groepswandeling). Wacht even lang als op de
   * weerbonus: antwoordt ze niet, dan is er geen groepsbonus.
   *
   * @param properties de instellingen
   * @return de client
   */
  @Bean
  public RestClient groupRestClient(WalkProperties properties) {
    return client(properties.groupServiceUrl(), properties.weatherTimeout());
  }

  private RestClient client(String baseUrl, Duration timeout) {
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(timeout);
    return RestClient.builder().requestFactory(factory).baseUrl(baseUrl).build();
  }
}
