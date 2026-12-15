package be.stepire.scoreservice.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestClient;

/** Zet de instellingen, de spelregels en de HTTP-clients naar de andere services klaar. */
@Configuration
@EnableConfigurationProperties({ScoreProperties.class, RankingProperties.class, DailyRules.class})
@EnableScheduling
public class ScoreConfig {

  /**
   * De spelregels als eigen bean, zodat de rekenklassen enkel de regels nodig hebben.
   *
   * @param properties de instellingen
   * @return de regels
   */
  @Bean
  public ScoreRules scoreRules(ScoreProperties properties) {
    return properties.rules();
  }

  /**
   * Client naar de map-service (straten met hun lijnen).
   *
   * @param properties de instellingen
   * @return de client
   */
  @Bean
  public RestClient mapRestClient(ScoreProperties properties) {
    return client(properties.mapServiceUrl(), properties.timeout());
  }

  /**
   * Client naar de auth-service (namen en kleuren van spelers).
   *
   * @param properties de instellingen
   * @return de client
   */
  @Bean
  public RestClient authRestClient(ScoreProperties properties) {
    return client(properties.authServiceUrl(), properties.timeout());
  }

  private RestClient client(String baseUrl, Duration timeout) {
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(timeout);
    return RestClient.builder().requestFactory(factory).baseUrl(baseUrl).build();
  }
}
